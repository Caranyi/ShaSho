package com.example.shashoapp.features.listaProductos.data.repository

import com.example.shashoapp.core.ApiServidor
import com.example.shashoapp.core.EstadoConexion
import com.example.shashoapp.core.SesionUsuario
import com.example.shashoapp.core.database.guardarArchivo
import com.example.shashoapp.core.database.leerArchivo
import com.example.shashoapp.features.listaProductos.data.model.ProductoDto
import com.example.shashoapp.features.listaProductos.data.model.toDomain
import com.example.shashoapp.features.listaProductos.domain.model.Producto
import com.example.shashoapp.features.listaProductos.domain.repository.ProductoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class ProductoRepositoryImpl : ProductoRepository {
    private val mutexPendientes = Mutex()

    private fun usuarioActual(): Int = SesionUsuario.getIdUsuario() ?: -1

    private fun archivoProductos(idLista: Int): String =
        if (idLista > 0) "productos_$idLista.json"
        else "productos_u${usuarioActual()}_l$idLista.json"

    private fun productosPendientes(idLista: Int): String =
        if (idLista > 0) "productos_pendientes_$idLista.json"
        else "productos_pendientes_u${usuarioActual()}_l$idLista.json"

    //PRODUCTOS QUE YA ESTAN EN LA BD
    private fun productosEditados(idLista: Int): String = "productos_editados_$idLista.json"


    private suspend fun subirProductosEditados(idLista: Int) {
        mutexPendientes.withLock {
            val archivo = productosEditados(idLista)
            val editados = Json.decodeFromString<List<ProductoDto>>(leerArchivo(archivo) ?: "[]")
            if (editados.isEmpty()) {
                return@withLock
            }

            val restantes = mutableListOf<ProductoDto>()

            for (producto in editados) {
                try {
                    var imagenBytes: ByteArray? = null
                    if (producto.imagen.isNotBlank()){
                        imagenBytes = kotlin.io.encoding.Base64.decode(producto.imagen)
                    }
                    //SI EL PRODUCTO YA NO EXISTE, SE ELIMINA
                    ApiServidor.editarProducto(
                        idLista, producto.id, producto.nombre, producto.precio,
                        producto.tienda, producto.tipo, producto.cantidad, imagenBytes
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    restantes.add(producto)
                }
            }

            guardarArchivo(archivo, Json.encodeToString(restantes))
        }
    }

    // se va a pedir al servidor (modo online)
    override suspend fun getProductosDeLista(idLista: Int): List<Producto> {
        val archivo = "productos_$idLista.json"

        // ONLINE: actualiza el archivo con lo que tenga el servidor
        if (EstadoConexion.getConexion()) {
            //SUBIR EDITADOS SIN CONEXION
            subirProductosEditados(idLista)
            try {
                val texto = ApiServidor.getProductos(idLista)
                guardarArchivo(archivo, texto)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }

        val guardados = try {
            Json.decodeFromString<List<ProductoDto>>(
                leerArchivo(archivo) ?: "[]"
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }

        val pendientes = mutexPendientes.withLock {
            Json.decodeFromString<List<ProductoDto>>(
                leerArchivo(productosPendientes(idLista)) ?: "[]"
            )
        }

        return (guardados + pendientes).map { it.toDomain() }
    }

    override suspend fun crearProducto(
        idLista: Int,
        nombre: String,
        tipo: String,
        cantidad: Int,
        precio: Double,
        tienda: String,
        imagenBytes: ByteArray?
    ) {
        if (EstadoConexion.getConexion() && idLista > 0) {
            try {
                val nuevoId = ApiServidor.crearProducto(
                    idLista, nombre, precio, tienda, tipo, cantidad, imagenBytes
                )
                if (nuevoId > 0) {
                    val texto = ApiServidor.getProductos(idLista)
                    guardarArchivo(archivoProductos(idLista), texto)
                    return
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }
        mutexPendientes.withLock {
            val archivo = productosPendientes(idLista)
            val texto = leerArchivo(archivo) ?: "[]"
            val pendientes = Json.decodeFromString<List<ProductoDto>>(texto)
            val nuevoId = minOf(0, pendientes.minOfOrNull { it.id } ?: 0) - 1

            val nuevoproducto = ProductoDto(
                id = nuevoId,
                nombre = nombre,
                precio = precio,
                tipo = tipo,
                tienda = tienda,
                cantidad = cantidad,
                checked = false,
                imagen = imagenBytes?.let { kotlin.io.encoding.Base64.encode(it) } ?: ""
            )
            guardarArchivo(archivo, Json.encodeToString(pendientes + nuevoproducto))
        }
    }

    override suspend fun actualizaMarcado(
        idLista: Int,
        idProducto: Int,
        marcado: Boolean,
        idUsuarioMark: Int?
    ) {
        if (EstadoConexion.getConexion() && idProducto > 0) {
            try {
                ApiServidor.actualizarMarcado(idLista, idProducto, marcado, idUsuarioMark)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("Offline / servidor no disponible al actualizar marcado: ${e.message}")
            }
        }
        mutexPendientes.withLock {
            val archivos = listOf(
                "productos_$idLista.json",
                productosPendientes(idLista)
            )

            for (a in archivos) {
                val texto = leerArchivo(a) ?: continue

                try {
                    val productos = Json.decodeFromString<List<ProductoDto>>(texto)
                    if (productos.none { it.id == idProducto }) continue

                    val actualizados = productos.map { producto ->
                        if (producto.id == idProducto) {
                            producto.copy(
                                checked = marcado,
                                idUsuarioMark = idUsuarioMark
                            )
                        } else {
                            producto
                        }
                    }

                    guardarArchivo(a, Json.encodeToString(actualizados))
                    return@withLock
                } catch (e: Exception) {
                    println("Error al deserializar")
                }
            }
        }
    }

    override suspend fun actualizarCantidad(idLista: Int, idProducto: Int, nuevaCantidad: Int) {
        if (nuevaCantidad < 1)
            return

        if (EstadoConexion.getConexion() && idProducto > 0) {
            try {
                ApiServidor.actualizarCantidad(nuevaCantidad, idLista, idProducto)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }

        mutexPendientes.withLock {
            val archivo =
                if (idProducto < 0) {
                    productosPendientes(idLista)
                } else {
                    "productos_$idLista.json"
                }

            val productos = Json.decodeFromString<List<ProductoDto>>(leerArchivo(archivo) ?: "[]")

            val actualizados = productos.map { producto ->
                if (producto.id == idProducto) {
                    producto.copy(cantidad = nuevaCantidad)
                } else {
                    producto
                }
            }

            guardarArchivo(
                archivo,
                Json.encodeToString(actualizados)
            )
        }
    }

    override suspend fun eliminarProducto(idLista: Int, idProducto: Int) {
        if (EstadoConexion.getConexion() && idProducto > 0) {
            try {
                ApiServidor.eliminarProducto(idLista, idProducto)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }

        mutexPendientes.withLock {
            val archivo =
                if (idProducto < 0) {
                    productosPendientes(idLista)
                } else {
                    "productos_$idLista.json"
                }

            val productos = Json.decodeFromString<List<ProductoDto>>(leerArchivo(archivo) ?: "[]")
            val elim = productos.filterNot { it.id == idProducto }

            guardarArchivo(archivo, Json.encodeToString(elim))
        }
    }


    override suspend fun editarProducto(
        idLista: Int,
        idProducto: Int,
        nombre: String,
        tipo: String,
        cantidad: Int,
        precio: Double,
        tienda: String,
        imagenBytes: ByteArray?
    ) {
        var subida = false

        //ONLINE
        if (EstadoConexion.getConexion() && idProducto > 0) {
            try {
                ApiServidor.editarProducto(
                    idLista, idProducto, nombre, precio, tienda, tipo, cantidad, imagenBytes
                )
                subida = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

            }
        }

        //OFFINE Y ONLINE
        var imagenTexto = ""
        if (imagenBytes != null) {
            imagenTexto = kotlin.io.encoding.Base64.encode(imagenBytes)
        }

        mutexPendientes.withLock {
            val archivo: String
            if (idProducto < 0) {
                archivo = productosPendientes(idLista)
            } else {
                archivo = "productos_$idLista.json"
            }

            val productos = Json.decodeFromString<List<ProductoDto>>(leerArchivo(archivo) ?: "[]")

            
            val actualizados = productos.map { producto ->
                if (producto.id == idProducto) {
                    producto.copy(
                        nombre = nombre,
                        tipo = tipo,
                        cantidad = cantidad,
                        precio = precio,
                        tienda = tienda,
                        imagen = imagenTexto
                    )
                } else {
                    producto
                }
            }

            guardarArchivo(archivo, Json.encodeToString(actualizados))
            
            if (idProducto > 0 && !subida) {
                val editado = actualizados.firstOrNull { it.id == idProducto }
                if (editado != null) {
                    val archivoEditados = productosEditados(idLista)
                    val editados = Json.decodeFromString<List<ProductoDto>>(leerArchivo(archivoEditados) ?: "[]")
                    //si ya estaba apuntado, se sustituye por la version nueva
                    val nuevos = editados.filterNot { it.id == idProducto } + editado
                    guardarArchivo(archivoEditados, Json.encodeToString(nuevos))
                }
            }
        }
    }


}
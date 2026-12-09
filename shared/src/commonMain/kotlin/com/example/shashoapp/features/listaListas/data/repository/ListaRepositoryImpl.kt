package com.example.shashoapp.features.listaListas.data.repository

import androidx.compose.ui.text.toLowerCase
import com.example.shashoapp.core.ApiServidor
import com.example.shashoapp.core.AppPreferences
import com.example.shashoapp.core.EstadoConexion
import com.example.shashoapp.core.SesionUsuario
import com.example.shashoapp.core.TextosApp
import com.example.shashoapp.features.listaListas.data.model.ListaDto
import com.example.shashoapp.features.listaListas.data.model.toDomain
import com.example.shashoapp.features.listaListas.domain.model.Lista
import com.example.shashoapp.features.listaListas.domain.repository.ListaRepository
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException
import com.example.shashoapp.core.database.guardarArchivo
import com.example.shashoapp.core.database.leerArchivo
import kotlinx.serialization.encodeToString
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.decodeFromString

class ListaRepositoryImpl : ListaRepository{

    //archivo de las listas
    private fun archivo_listas(idUsuario:Int?) = "listas_${idUsuario ?: 0}.json"
    private val mutexPendientes = Mutex()

    //Necesitamos una función que: no habiendo conexión, me guarde las listas en local
    //para subirlas luego al server
    private fun listasPendientes(idUsuario: Int) = "listas_pendientes_$idUsuario.json"

    private fun listasEditadas(idUsuario: Int) = "listas_editadas_$idUsuario.json"

    private suspend fun subirListasEditadas(usuario: Int) { //SUBIR LISTAS EDITADAS SIN CONEXION
        mutexPendientes.withLock {
            val archivo = listasEditadas(usuario)
            val editadas = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivo) ?: "[]")
            if (editadas.isEmpty()) {
                return@withLock
            }

            val restantes = mutableListOf<ListaDto>()
            for (lista in editadas) {
                try {
                    var imagenBytes: ByteArray? = null
                    if (lista.imagen.isNotBlank()) {
                        imagenBytes = kotlin.io.encoding.Base64.decode(lista.imagen)
                    }
                    //si el servidor responde false (la lista ya no existe), se descarta
                    ApiServidor.editarLista(lista.id, lista.nombre, imagenBytes)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    //sin red: se queda pendiente
                    restantes.add(lista)
                }
            }
            guardarArchivo(archivo, Json.encodeToString(restantes))
        }
    }

    override suspend fun getListas(idUsuario: Int?): List<Lista>{

        val usuario = idUsuario ?: return emptyList()
        val archivo = archivo_listas(usuario)

        //ONLINE: actualiza el archivo con lo que diga el servidor
        if (EstadoConexion.getConexion()) {

            subirListasEditadas(usuario)

            try {
                val texto = ApiServidor.getListas(usuario)
                guardarArchivo(archivo, texto)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                //No pasa nada, continua con lo guardado en local si falla la red
            }
        }

        //leemos las listas guardadas
        val guardadas = try {
            Json.decodeFromString<List<ListaDto>>(leerArchivo(archivo) ?: "[]")
        }catch (e: CancellationException){
            throw e
        } catch (e: Exception){
            emptyList()
        }

        //Leemos las pendientes
        val pendientes = mutexPendientes.withLock {
            Json.decodeFromString<List<ListaDto>>(
                leerArchivo(listasPendientes(usuario)) ?: "[]"
            )
        }

        return (guardadas + pendientes).map {it.toDomain()}
    }

    override suspend fun compartirLista(idLista: Int, correo: String): Result<Unit> {
        val textos = TextosApp.get(AppPreferences.idioma.value)
        val correoLimpio = correo.trim().lowercase()

        //CONEXION
        var codigo: Int = try {
            ApiServidor.compartirLista(idLista, correoLimpio)
        } catch (e: Exception) {
            return Result.failure(Exception("${textos.errorConexionServidor}: ${e.message}"))
        }

        //RESPUESTAS
        if(codigo == 1)
            return Result.success(Unit)
        else if (codigo == -1) {
            return Result.failure(IllegalArgumentException(textos.errorUsuarioNoExisteCorreo))
        }
        else if (codigo == 0) {
            return Result.failure(IllegalArgumentException(textos.errorUsuarioYaEnLista))
        }
        else{
            return Result.failure(Exception(textos.errorServidorCompartir))
        }
    }

    override suspend fun crearLista(
        nombre: String,
        idCreador: Int?,
        tipo: String,
        imagenBytes: ByteArray?
    ) {
        val textos = TextosApp.get(AppPreferences.idioma.value)
        val usuario = requireNotNull(idCreador) { textos.errorUsuarioNoEncontrado }
        require(nombre.isNotBlank()) { textos.errorNombreListaVacio }

        if (EstadoConexion.getConexion()) {
            try {
                val idServidor = ApiServidor.crearLista(
                    nombre = nombre.trim(),
                    idCreador = usuario,
                    tipo = tipo,
                    imagenBytes = imagenBytes
                )
                if (idServidor > 0) return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
            }
        }

        mutexPendientes.withLock {
            val archivo = listasPendientes(usuario)
            val texto = leerArchivo(archivo) ?: "[]"
            val pendientes = Json.decodeFromString<List<ListaDto>>(texto)
            val nuevoId = minOf(0, pendientes.minOfOrNull { it.id } ?: 0) - 1

            val nuevaLista = ListaDto(
                id = nuevoId,
                nombre = nombre.trim(),
                idCreador = usuario,
                cantidadProductos = 0,
                compartida = false,
                tipo = tipo,
                imagen = imagenBytes?.let { kotlin.io.encoding.Base64.encode(it) } ?: ""
            )

            guardarArchivo(archivo, Json.encodeToString(pendientes + nuevaLista))
        }
    }

    override suspend fun eliminarLista(idLista: Int) {
        if (EstadoConexion.getConexion() && idLista > 0) {
            try {
                ApiServidor.eliminarLista(idLista)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

            }
        }

        mutexPendientes.withLock {
            val idUsuario = SesionUsuario.getIdUsuario() ?: -1

            val archivos = listOf(
                "listas_$idUsuario.json",
                "listas_pendientes_$idUsuario.json",
                "listas_-1.json",
                "listas_pendientes_-1.json"
            )

            for (archivo in archivos) {
                val texto = leerArchivo(archivo) ?: continue

                try {
                    val listas = Json.decodeFromString<List<ListaDto>>(texto)

                    if (listas.any { it.id == idLista }) {
                        val filtradas = listas.filterNot { it.id == idLista }
                        guardarArchivo(archivo, Json.encodeToString(filtradas))
                    }
                } catch (e: Exception) {
                    println("Error al procesar el borrado")
                }
            }
        }
    }

    override  suspend fun sincronizarPendientes(idUsuario: Int?){
        val textos = TextosApp.get(AppPreferences.idioma.value)
        val archivo = archivo_listas(idUsuario)

        //devolvemos null -> porque sino, no se puede crear
        if(idUsuario == null)
            return

        if(idUsuario <= 0)
            return
        if(!EstadoConexion.getConexion())
            return

        //cogemos del id usuario y de idusuario -1
        val archivoUsuario = listasPendientes(idUsuario)
        val archivoListas = archivo_listas(idUsuario)

        val pendientes = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivoUsuario) ?: "[]")

        if(pendientes.isEmpty()) return


        for(lista in pendientes) {

            val imgBytes = if (lista.imagen.isNotBlank()) {
                runCatching { kotlin.io.encoding.Base64.decode(lista.imagen) }.getOrNull()
            } else null

            val idDef = ApiServidor.crearLista(lista.nombre, idUsuario, lista.tipo, imgBytes)

            check(idDef > 0) {
                textos.errorServidorValorInvalido
            }

            val listaCreada = lista.copy(id = idDef)

            val guardadas = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivo) ?: "[]")

            guardarArchivo(
                archivo,
                Json.encodeToString(
                    guardadas.filterNot {it.id == idDef} + listaCreada))


            val restantes = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivoUsuario) ?: "[]").filterNot {it.id == lista.id}

            guardarArchivo(
                archivoUsuario,
                Json.encodeToString(restantes)
            )
        }


    }

    //EDITAR LISTA
    override suspend fun editarLista(idLista: Int, nombre: String, imagenBytes: ByteArray?) {
        val textos = TextosApp.get(AppPreferences.idioma.value)
        if (!nombre.isNotBlank()) {
            throw IllegalArgumentException(textos.errorNombreListaVacio)
        }

        //coger el idusuario
        val usuario = SesionUsuario.getIdUsuario() ?: -1

        var subida = false



        //ONLINE
        if (EstadoConexion.getConexion() && idLista > 0) {
            try {
                ApiServidor.editarLista(idLista, nombre.trim(), imagenBytes)
                subida = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {

            }
        }

        //OFFLINE Y ONLINE
        var imagenTexto = ""
        if (imagenBytes != null) {
            imagenTexto = kotlin.io.encoding.Base64.encode(imagenBytes)
        }

        mutexPendientes.withLock {
            val archivo: String
            if (idLista > 0) {
                archivo = archivo_listas(usuario)
            } else {
                archivo = listasPendientes(usuario)
            }

            val listas = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivo) ?: "[]")

            val actualizadas = listas.map { lista ->
                if (lista.id == idLista) {
                    lista.copy(nombre = nombre.trim(), imagen = imagenTexto)
                } else {
                    lista
                }
            }

            guardarArchivo(archivo, Json.encodeToString(actualizadas))


            if (idLista > 0 && !subida) {
                val editada = actualizadas.firstOrNull { it.id == idLista }
                if (editada != null) {
                    val archivoEditadas = listasEditadas(usuario)
                    val editadas = Json.decodeFromString<List<ListaDto>>(leerArchivo(archivoEditadas) ?: "[]")
                    //si ya estaba apuntada, se sustituye por la version nueva
                    val nuevas = editadas.filterNot { it.id == idLista } + editada
                    guardarArchivo(archivoEditadas, Json.encodeToString(nuevas))
                }
            }
        }
    }





}
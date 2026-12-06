package com.example.shashoapp.features.listaProductos.domain.usecase

import com.example.shashoapp.core.AppPreferences
import com.example.shashoapp.core.TextosApp
import com.example.shashoapp.features.listaProductos.domain.repository.ProductoRepository

class EditarProductoUseCase(private val repository: ProductoRepository){
    suspend operator fun invoke(
        idLista: Int,
        idProducto: Int,
        nombre: String,
        tipo: String,
        cantidad: Int,
        precio: Double,
        tienda: String,
        imagenBytes: ByteArray? = null
    ) {
        val textos = TextosApp.get(AppPreferences.idioma.value)

        if (nombre.isBlank()) {
            throw IllegalArgumentException(textos.errorNombreProductoVacio)
        }

        if (cantidad <= 0) {
            throw IllegalArgumentException(textos.errorCantidadMayorCero)
        }

        if (precio < 0) {
            throw IllegalArgumentException(textos.errorPrecioNegativo)
        }

        repository.editarProducto(
            idLista,
            idProducto,
            nombre,
            tipo,
            cantidad,
            precio,
            tienda,
            imagenBytes
        )
    }
}

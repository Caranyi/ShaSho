package com.example.shashoapp.features.listaListas.domain.usecase

import com.example.shashoapp.core.AppPreferences
import com.example.shashoapp.core.TextosApp
import com.example.shashoapp.features.listaListas.domain.repository.ListaRepository


class EditarListaUseCase(private val repository: ListaRepository) {
    suspend operator fun invoke(idLista: Int, nombre: String, imagenBytes: ByteArray? = null){

        val textos = TextosApp.get(AppPreferences.idioma.value)

        if (nombre.isBlank()) {
            throw IllegalArgumentException(textos.errorNombreListaVacio)
        }

        repository.editarLista(idLista, nombre.trim(), imagenBytes)
    }
}

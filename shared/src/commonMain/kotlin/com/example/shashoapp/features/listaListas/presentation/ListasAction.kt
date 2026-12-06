package com.example.shashoapp.features.listaListas.presentation

import com.example.shashoapp.features.listaListas.domain.model.Lista

sealed interface ListasAction {
    data class OnListaClick(val lista: Lista) : ListasAction
    data object AbrirCrearLista : ListasAction
    data object CerrarCrearLista: ListasAction

    data class EliminarLista(val idLista:Int) : ListasAction

    data class GuardarLista(
        val nombre: String,
        val tipo: String,
        val imagenBytes: ByteArray? = null
    ) : ListasAction


    data class AbrirEditarLista(val lista: Lista) : ListasAction
    data object CerrarEditarLista : ListasAction

    data class GuardarCambiosLista(val idLista: Int, val nombre: String, val imagenBytes: ByteArray? = null) : ListasAction

}
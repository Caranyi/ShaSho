package com.example.shashoapp.features.listaListas.presentation

import com.example.shashoapp.features.listaListas.domain.model.Lista

data class ListasState(
    val listas: List<Lista> = emptyList(),
    val isLoading: Boolean = false,
    val guardandoLista: Boolean = false,
    val mostrarCrear: Boolean = false,
    val listaEditar: Lista? = null //para editar listas
){
}
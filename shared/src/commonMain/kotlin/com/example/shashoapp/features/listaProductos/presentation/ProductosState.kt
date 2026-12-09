package com.example.shashoapp.features.listaProductos.presentation

import com.example.shashoapp.features.listaProductos.domain.model.Producto

data class ProductosState(
    val productosLista: List<Producto> = emptyList(),
    val productosDisponibles: List<Producto> = emptyList(),
    val showCreateMenu: Boolean = false, //CREAR PRODUCTO
    //COMPARTIR LISTA
    val mostrarCompartir: Boolean = false,
    val correoCompartir: String = "",
    val mensajeCompartir: String? = null,
    val productoEditar: Producto? = null,

    val guardandoProducto:Boolean = false

)
package com.example.shashoapp.features.listaProductos.presentation

import com.example.shashoapp.features.listaProductos.domain.model.Producto

sealed interface ProductosAction{
    data object AbrirMenuCrear: ProductosAction
    data object CerrarMenuCrear: ProductosAction
    data class ToggleChecked(val idProducto:Int) : ProductosAction
    data class IncrementarCantidad(val idProducto:Int) : ProductosAction
    data class DecrementarCantidad(val idProducto:Int) : ProductosAction
    data class ConfirmarProductos(val nuevosProductos: List<Producto>) : ProductosAction
    //COMPARTIR LISTA
    data object AbrirCompartir: ProductosAction
    data object CerrarCompartir: ProductosAction
    data class OnCorreoChange(val correo: String): ProductosAction
    data object ConfirmarCompartir: ProductosAction

    data class CambiarFiltro(val filtro: FiltroProductos) : ProductosAction
    data class GuardarProducto(
        val nombre: String,
        val tipo: String,
        val cantidad: Int,
        val precio: Double,
        val tienda: String,
        val imagenBytes: ByteArray? = null
    ) : ProductosAction

    data class EliminarProducto(val idProducto: Int) : ProductosAction

    data class AbrirEditarProducto(val producto: Producto) : ProductosAction
    data object CerrarEditarProducto : ProductosAction


    data class GuardarCambiosProducto(
        val idProducto: Int,
        val nombre: String,
        val tipo: String,
        val cantidad: Int,
        val precio: Double,
        val tienda: String,
        val imagenBytes: ByteArray? = null
    ) : ProductosAction

}

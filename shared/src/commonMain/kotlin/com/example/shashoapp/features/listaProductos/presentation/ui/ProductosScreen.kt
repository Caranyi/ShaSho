package com.example.shashoapp.features.listaProductos.presentation.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shashoapp.core.AppPreferences
import com.example.shashoapp.core.EstadoConexion
import com.example.shashoapp.core.TextosApp
import com.example.shashoapp.features.listaProductos.presentation.ProductosAction
import com.example.shashoapp.features.listaProductos.presentation.ProductosState
import com.example.shashoapp.features.listaProductos.presentation.ProductosViewModel
import org.jetbrains.compose.resources.painterResource
import shashoapp.shared.generated.resources.Res
import shashoapp.shared.generated.resources.arrowLeft
import shashoapp.shared.generated.resources.reparto
import com.example.shashoapp.features.listaProductos.presentation.FiltroProductos
import shashoapp.shared.generated.resources.filtro

@Composable
fun ProductosScreenRoot(
    viewModel: ProductosViewModel,
    listaNombre: String,
    onVolver: () -> Unit,
    onHome: () -> Unit,
    onReparto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProductosScreen(
        state = state,
        listaNombre = listaNombre,
        onAction = viewModel::onAction,
        onVolver = onVolver,
        onHome = onHome,
        onReparto = onReparto,
        modifier = modifier
    )
}

@Composable
fun ProductosScreen(
    state: ProductosState,
    listaNombre: String,
    onAction: (ProductosAction) -> Unit,
    onVolver: () -> Unit,
    onReparto: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val idioma by AppPreferences.idioma.collectAsStateWithLifecycle()
    val textos = TextosApp.get(idioma)

    var filtroMenuAbierto by remember { mutableStateOf(false) }
    var selectorTipoAbierto by remember { mutableStateOf(false) }
    var selectorSupermercadoAbierto by remember { mutableStateOf(false) }

    val productosVisibles = when (state.filtroActivo) {
        FiltroProductos.TODOS -> state.productosLista

        FiltroProductos.ALIMENTACION ->
            state.productosLista.filter { it.tipo == "alimentación" }

        FiltroProductos.OTROS ->
            state.productosLista.filter { it.tipo == "otros" }

        FiltroProductos.MERCADONA ->
            state.productosLista.filter { it.tienda.lowercase() == "mercadona" }

        FiltroProductos.CARREFOUR ->
            state.productosLista.filter { it.tienda.lowercase() == "carrefour" }

        FiltroProductos.LIDL ->
            state.productosLista.filter { it.tienda.lowercase() == "lidl" }

        FiltroProductos.ALDI ->
            state.productosLista.filter { it.tienda.lowercase() == "aldi" }

        FiltroProductos.DIA ->
            state.productosLista.filter { it.tienda.lowercase() == "dia" }

        FiltroProductos.PRECIO_ASCENDENTE ->
            state.productosLista.sortedBy { it.precio }

        FiltroProductos.PRECIO_DESCENDENTE ->
            state.productosLista.sortedByDescending { it.precio }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxSize()
        ) {
            // SECCIÓN 2: TÍTULO DE LA LISTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onVolver) {
                    Icon(
                        painter = painterResource(Res.drawable.arrowLeft),
                        contentDescription = textos.anterior,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(34.dp))

                Text(
                    text = listaNombre,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // SECCIÓN 3: IDENTIFICADOR DE LISTA Y BOTONES DE FILTRADO Y REPARTO
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = textos.listaCabecera,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (EstadoConexion.getConexion()) {
                        // COMPARTIR LISTA
                        TextButton(onClick = { onAction(ProductosAction.AbrirCompartir) }) {
                            Text(
                                text = textos.anadirPersona,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        OutlinedButton(
                            onClick = onReparto,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = textos.repartoTitulo,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box {
                        OutlinedButton(
                            onClick = { filtroMenuAbierto = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                            Icon(
                                painter = painterResource(Res.drawable.filtro),
                                contentDescription = textos.filtrarProductos,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = filtroMenuAbierto,
                            onDismissRequest = { filtroMenuAbierto = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(textos.filtrarPorTipoProducto) },
                                onClick = {
                                    filtroMenuAbierto = false
                                    selectorTipoAbierto = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text(textos.filtrarPorSupermercado) },
                                onClick = {
                                    filtroMenuAbierto = false
                                    selectorSupermercadoAbierto = true
                                }
                            )

                            DropdownMenuItem(
                                text = { Text(textos.precioAscendente) },
                                onClick = {
                                    onAction(
                                        ProductosAction.CambiarFiltro(FiltroProductos.PRECIO_ASCENDENTE)
                                    )
                                    filtroMenuAbierto = false
                                }
                            )

                            DropdownMenuItem(
                                text = { Text(textos.precioDescendente) },
                                onClick = {
                                    onAction(
                                        ProductosAction.CambiarFiltro(FiltroProductos.PRECIO_DESCENDENTE)
                                    )
                                    filtroMenuAbierto = false
                                }
                            )

                            DropdownMenuItem(
                                text = { Text(textos.mostrarTodos) },
                                onClick = {
                                    onAction(ProductosAction.CambiarFiltro(FiltroProductos.TODOS))
                                    filtroMenuAbierto = false
                                }
                            )
                        }
                    }
                }
            }

            // SECCIÓN 4: LISTA DE PRODUCTOS
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (state.productosLista.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = textos.listaVacia,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 16.sp
                        )
                    }
                } else if (productosVisibles.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = textos.sinProductosCoincidentes,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(
                            items = productosVisibles,
                            key = { _, producto -> producto.id }
                        ) { _, producto ->
                            ProductoItem(
                                producto = producto,
                                showCheckBox = true,
                                ensenyaCantidad = true,
                                onCardClick = {
                                    onAction(ProductosAction.ToggleChecked(producto.id))
                                },
                                onCheckedChange = {
                                    onAction(ProductosAction.ToggleChecked(producto.id))
                                },
                                incrementarCantidad = {
                                    onAction(ProductosAction.IncrementarCantidad(producto.id))
                                },
                                decrementarCantidad = {
                                    onAction(ProductosAction.DecrementarCantidad(producto.id))
                                },
                                onEliminar = {
                                    onAction(ProductosAction.EliminarProducto(producto.id))
                                },
                                onLongClick = {
                                    onAction(ProductosAction.AbrirEditarProducto(producto))
                                }
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(72.dp))
                        }
                    }
                }
            }
        }

        //selectores de tipo para el filtrado
        if (selectorTipoAbierto) {
            AlertDialog(
                onDismissRequest = { selectorTipoAbierto = false },
                title = {
                    Text(textos.filtrarPorTipoProducto)
                },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.ALIMENTACION)
                                )
                                selectorTipoAbierto = false
                            }
                        ) {
                            Text(textos.alimentacion)
                        }

                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.OTROS)
                                )
                                selectorTipoAbierto = false
                            }
                        ) {
                            Text(textos.otros)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectorTipoAbierto = false }) {
                        Text(textos.cancelar)
                    }
                }
            )
        }

        //selectores de supermercado para el filtro
        if (selectorSupermercadoAbierto) {
            AlertDialog(
                onDismissRequest = { selectorSupermercadoAbierto = false },
                title = {
                    Text(textos.filtrarPorSupermercado)
                },
                text = {
                    Column {
                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.MERCADONA)
                                )
                                selectorSupermercadoAbierto = false
                            }
                        ) {
                            Text("Mercadona")
                        }

                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.CARREFOUR)
                                )
                                selectorSupermercadoAbierto = false
                            }
                        ) {
                            Text("Carrefour")
                        }

                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.LIDL)
                                )
                                selectorSupermercadoAbierto = false
                            }
                        ) {
                            Text("Lidl")
                        }

                        TextButton(
                            onClick = {
                                onAction(
                                    ProductosAction.CambiarFiltro(FiltroProductos.ALDI)
                                )
                                selectorSupermercadoAbierto = false
                            }
                        ) {
                            Text("Aldi")
                        }

                        TextButton(
                            onClick = {
                                onAction(ProductosAction.CambiarFiltro(FiltroProductos.DIA))
                                selectorSupermercadoAbierto = false
                            }
                        ) {
                            Text("DIA")
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { selectorSupermercadoAbierto = false }) {
                        Text(textos.cancelar)
                    }
                }
            )
        }

        // SECCIÓN 6: BOTÓN FLOTANTE AÑADIR PRODUCTO
        Button(
            onClick = { onAction(ProductosAction.AbrirMenuCrear) },
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF673AB7)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 90.dp, end = 16.dp)
                .size(56.dp)
        ) {
            Text(
                text = "+",
                fontSize = 28.sp,
                color = Color.White,
                textAlign = TextAlign.Center
            )
        }

        // SECCIÓN 7: DESPLEGABLE DE AÑADIR CATÁLOGO DE PRODUCTOS
        if (state.showCreateMenu) {
            CrearProducto(
                onDismissRequest = { onAction(ProductosAction.CerrarMenuCrear) },
                onGuardar = { nombre, tipo, cantidad, precio, tienda, imagenBytes ->
                    onAction(
                        ProductosAction.GuardarProducto(
                            nombre, tipo, cantidad, precio, tienda, imagenBytes
                        )
                    )
                },
                guardando = state.guardandoProducto
            )
        }

        //SECCION 7.5 EDITAR PRODUCTO
        val productoEditar = state.productoEditar
        if (productoEditar != null) {
            EditarProducto(
                producto = productoEditar,
                onDismissRequest = { onAction(ProductosAction.CerrarEditarProducto) },
                onGuardar = { nombre, tipo, cantidad, precio, tienda, imagenBytes ->
                    onAction(ProductosAction.GuardarCambiosProducto(
                            productoEditar.id, nombre, tipo, cantidad, precio, tienda, imagenBytes
                        )
                    )
                }
            )
        }

        // SECCIÓN 8: COMPARTIR LISTA
        if (state.mostrarCompartir) {
            AlertDialog(
                onDismissRequest = { onAction(ProductosAction.CerrarCompartir) },
                title = { Text(textos.anadirPersona) },
                text = {
                    Column {
                        OutlinedTextField(
                            value = state.correoCompartir,
                            onValueChange = { onAction(ProductosAction.OnCorreoChange(it)) },
                            label = { Text(textos.correo) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                autoCorrectEnabled = false
                            )
                        )
                        state.mensajeCompartir?.let { mensaje ->
                            Text(
                                text = mensaje,
                                color = Color.Red,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { onAction(ProductosAction.ConfirmarCompartir) }) {
                        Text(textos.anadir)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onAction(ProductosAction.CerrarCompartir) }) {
                        Text(textos.cancelar)
                    }
                }
            )
        }
    }
}
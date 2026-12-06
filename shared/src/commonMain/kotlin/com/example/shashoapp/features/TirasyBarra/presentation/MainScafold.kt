package com.example.shashoapp.features.TirasyBarra.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shashoapp.core.AppPreferences
import com.example.shashoapp.core.TextosApp
import shashoapp.shared.generated.resources.Res
import shashoapp.shared.generated.resources.addCircle
import shashoapp.shared.generated.resources.home
import shashoapp.shared.generated.resources.settings

@Composable
fun MainScafold(
    onInicio: () -> Unit,
    onAjustes: (() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    Scaffold(
        topBar = {
            Tira(
                onClickLogo = onInicio,
                onAjustes = onAjustes
            )
        }
    ) { innerPadding ->
        content(innerPadding)
    }
}
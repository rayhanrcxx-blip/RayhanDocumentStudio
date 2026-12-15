package com.rayhan.documentstudio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.engine.A4LayoutEngine
import com.rayhan.documentstudio.model.PaperPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun A4LayoutScreen(vm: StudioViewModel, navController: NavController) {
    var renderedSheet by remember { mutableStateOf(vm.currentPreviewBitmap) }

    fun refreshSheet() {
        val img = vm.currentPreviewBitmap ?: vm.currentOriginalBitmap ?: return
        renderedSheet = A4LayoutEngine.renderPaperSheet(listOf(img), vm.paperConfig)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("A4 & Paper Studio", "A4 ও পেপার স্টুডিও")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        renderedSheet?.let { vm.loadBitmapIntoStudio(it) }
                        vm.exportCurrent("A4_Layout_${System.currentTimeMillis()}", asPng = false)
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                renderedSheet?.let {
                    Image(bitmap = it.asImageBitmap(), contentDescription = "Paper Preview", modifier = Modifier.fillMaxSize())
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PaperPreset.entries) { preset ->
                    FilterChip(
                        selected = vm.paperConfig.preset == preset,
                        onClick = {
                            vm.paperConfig = vm.paperConfig.copy(preset = preset)
                            refreshSheet()
                        },
                        label = { Text(preset.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(150, 200, 300).forEach { dpi ->
                    FilterChip(
                        selected = vm.paperConfig.dpi == dpi,
                        onClick = {
                            vm.paperConfig = vm.paperConfig.copy(dpi = dpi)
                            refreshSheet()
                        },
                        label = { Text("$dpi DPI") }
                    )
                }
                FilterChip(
                    selected = vm.paperConfig.landscape,
                    onClick = {
                        vm.paperConfig = vm.paperConfig.copy(landscape = !vm.paperConfig.landscape)
                        refreshSheet()
                    },
                    label = { Text(vm.t("Landscape", "ল্যান্ডস্কেপ")) }
                )
                FilterChip(
                    selected = vm.paperConfig.showCuttingLines,
                    onClick = {
                        vm.paperConfig = vm.paperConfig.copy(showCuttingLines = !vm.paperConfig.showCuttingLines)
                        refreshSheet()
                    },
                    label = { Text(vm.t("Cut Lines", "কাটিং লাইন")) }
                )
            }
        }
    }
}

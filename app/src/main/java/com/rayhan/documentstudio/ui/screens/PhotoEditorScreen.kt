package com.rayhan.documentstudio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.model.EditorTool
import com.rayhan.documentstudio.model.MagicFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(vm: StudioViewModel, navController: NavController) {
    var showLayersPanel by remember { mutableStateOf(false) }
    var showMagicFilters by remember { mutableStateOf(false) }
    var filterIntensity by remember { mutableFloatStateOf(1f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("Photo Editor", "ফটো এডিটর")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.undo() }) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { vm.redo() }) {
                        Icon(Icons.Default.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { showLayersPanel = !showLayersPanel }) {
                        Icon(Icons.Default.Layers, contentDescription = "Layers")
                    }
                    IconButton(onClick = { vm.exportCurrent("RayhanEdit_${System.currentTimeMillis()}", asPng = true) }) {
                        Icon(Icons.Default.Save, contentDescription = "Export")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Center Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                vm.currentPreviewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Canvas",
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                    )
                } ?: Text(vm.t("Open an image from Gallery or Scanner", "গ্যালারি বা স্ক্যানার থেকে ছবি খুলুন"), color = Color.White)
            }

            // Layers Panel (Toggleable)
            if (showLayersPanel) {
                Surface(tonalElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(vm.t("Layers", "লেয়ারসমূহ"), style = MaterialTheme.typography.titleSmall)
                            Row {
                                TextButton(onClick = { vm.duplicateActiveLayer() }) {
                                    Text(vm.t("Duplicate", "ডুপ্লিকেট"))
                                }
                                TextButton(onClick = { vm.flattenAllLayers() }) {
                                    Text(vm.t("Flatten", "ফ্ল্যাটেন"))
                                }
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(vm.layers) { idx, layer ->
                                FilterChip(
                                    selected = vm.activeLayerIndex == idx,
                                    onClick = { vm.activeLayerIndex = idx },
                                    label = { Text(layer.name) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                vm.layers[idx] = layer.copy(visible = !layer.visible)
                                                vm.recompositeLayers()
                                            },
                                            modifier = Modifier.size(18.dp)
                                        ) {
                                            Icon(
                                                if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = "Toggle Visibility"
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Magic Filters Strip
            if (showMagicFilters) {
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MagicFilter.entries) { mf ->
                            FilterChip(
                                selected = vm.currentMagicFilter == mf,
                                onClick = { vm.applyMagicFilter(mf, filterIntensity) },
                                label = { Text(vm.t(mf.labelEn, mf.labelBn)) }
                            )
                        }
                    }
                    Slider(
                        value = filterIntensity,
                        onValueChange = {
                            filterIntensity = it
                            vm.applyMagicFilter(vm.currentMagicFilter, it)
                        },
                        valueRange = 0f..1f
                    )
                }
            }

            // Bottom Tool Panel
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = { showMagicFilters = !showMagicFilters }) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(vm.t("Magic", "ম্যাজিক"))
                }
                Spacer(Modifier.width(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EditorTool.entries) { tool ->
                        FilterChip(
                            selected = vm.activeTool == tool,
                            onClick = { vm.activeTool = tool },
                            label = { Text(vm.t(tool.labelEn, tool.labelBn)) }
                        )
                    }
                }
            }
        }
    }
}

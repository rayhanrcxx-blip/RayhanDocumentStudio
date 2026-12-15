package com.rayhan.documentstudio.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.model.DocumentFilter
import com.rayhan.documentstudio.ui.navigation.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEnhanceScreen(vm: StudioViewModel, navController: NavController) {
    var showOriginal by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(vm.currentAdjustments.brightness) }
    var contrast by remember { mutableFloatStateOf(vm.currentAdjustments.contrast) }
    var sharpness by remember { mutableFloatStateOf(vm.currentAdjustments.sharpness) }

    val displayBmp = if (showOriginal) vm.currentOriginalBitmap else vm.currentPreviewBitmap

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("Document Enhance", "ডকুমেন্ট এনহ্যান্স")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showOriginal = !showOriginal }) {
                        Icon(Icons.Default.Compare, contentDescription = "Before/After")
                    }
                    IconButton(onClick = { vm.restoreOriginal() }) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore Original")
                    }
                    TextButton(onClick = { navController.navigate(Routes.A4_LAYOUT) }) {
                        Text(vm.t("A4 / PDF", "A4 / PDF"))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                displayBmp?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Document Preview",
                        modifier = Modifier.fillMaxSize()
                    )
                } ?: Text(vm.t("No image loaded", "কোনো ছবি লোড করা হয়নি"))
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(DocumentFilter.entries) { filter ->
                    FilterChip(
                        selected = vm.currentDocFilter == filter,
                        onClick = { vm.applyDocFilter(filter) },
                        label = { Text(vm.t(filter.labelEn, filter.labelBn)) }
                    )
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(vm.t("Brightness", "ব্রাইটনেস"))
                Slider(
                    value = brightness,
                    onValueChange = {
                        brightness = it
                        vm.applyDocFilter(vm.currentDocFilter, vm.currentAdjustments.copy(brightness = it))
                    },
                    valueRange = -100f..100f
                )
                Text(vm.t("Contrast", "কন্ট্রাস্ট"))
                Slider(
                    value = contrast,
                    onValueChange = {
                        contrast = it
                        vm.applyDocFilter(vm.currentDocFilter, vm.currentAdjustments.copy(contrast = it))
                    },
                    valueRange = 0.5f..2.2f
                )
                Text(vm.t("Sharpness & Text Clarity", "শার্পনেস ও টেক্সট ক্লিয়ারিটি"))
                Slider(
                    value = sharpness,
                    onValueChange = {
                        sharpness = it
                        vm.applyDocFilter(vm.currentDocFilter, vm.currentAdjustments.copy(sharpness = it))
                    },
                    valueRange = 0f..100f
                )
            }
        }
    }
}

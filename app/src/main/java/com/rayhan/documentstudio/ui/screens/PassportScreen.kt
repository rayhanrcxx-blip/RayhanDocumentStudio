package com.rayhan.documentstudio.ui.screens

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.engine.PassportEngine
import com.rayhan.documentstudio.model.PassportPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassportScreen(vm: StudioViewModel, navController: NavController) {
    val scope = rememberCoroutineScope()
    var showGuides by remember { mutableStateOf(true) }
    var a4SheetPreview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("Passport & ID Photo", "পাসপোর্ট ও ID ফটো")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        vm.exportCurrent("Passport_${System.currentTimeMillis()}", asPng = false)
                    }) {
                        Icon(Icons.Default.Save, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                vm.currentPreviewBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Passport Preview",
                        modifier = Modifier.fillMaxSize()
                    )
                    if (showGuides && !a4SheetPreview) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Head oval & eye-level alignment guides
                            drawOval(
                                color = Color.Cyan.copy(alpha = 0.7f),
                                topLeft = Offset(size.width * 0.28f, size.height * 0.14f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.44f, size.height * 0.56f),
                                style = Stroke(width = 3f)
                            )
                            drawLine(
                                color = Color.Yellow.copy(alpha = 0.7f),
                                start = Offset(0f, size.height * 0.42f),
                                end = Offset(size.width, size.height * 0.42f),
                                strokeWidth = 2f
                            )
                        }
                    }
                } ?: Text(vm.t("Import a portrait photo first", "প্রথমে একটি পোর্ট্রেট ছবি ইমপোর্ট করুন"))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PassportPreset.entries) { preset ->
                    FilterChip(
                        selected = vm.passportPreset == preset,
                        onClick = {
                            vm.passportPreset = preset
                            vm.currentOriginalBitmap?.let { orig ->
                                vm.currentPreviewBitmap = PassportEngine.cropToPassportRatio(orig, preset, 35f, 45f)
                            }
                        },
                        label = { Text(vm.t(preset.labelEn, preset.labelBn)) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    val src = vm.currentPreviewBitmap ?: return@Button
                    scope.launch(Dispatchers.Default) {
                        val out = PassportEngine.replaceBackgroundOffline(src, AndroidColor.WHITE)
                        withContext(Dispatchers.Main) { vm.currentPreviewBitmap = out }
                    }
                }) { Text(vm.t("White BG", "সাদা ব্যাকগ্রাউন্ড")) }

                Button(onClick = {
                    val src = vm.currentPreviewBitmap ?: return@Button
                    scope.launch(Dispatchers.Default) {
                        val out = PassportEngine.replaceBackgroundOffline(src, AndroidColor.rgb(37, 99, 235))
                        withContext(Dispatchers.Main) { vm.currentPreviewBitmap = out }
                    }
                }) { Text(vm.t("Blue BG", "নীল ব্যাকগ্রাউন্ড")) }

                OutlinedButton(onClick = {
                    val src = vm.currentPreviewBitmap ?: return@OutlinedButton
                    a4SheetPreview = true
                    vm.currentPreviewBitmap = PassportEngine.generateA4PassportSheet(src, vm.passportPreset)
                }) { Text(vm.t("A4 Sheet", "A4 শিট")) }
            }
        }
    }
}

package com.rayhan.documentstudio.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.engine.PdfManagerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolsScreen(vm: StudioViewModel, navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ocrResult by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("PDF Manager", "PDF ম্যানেজার")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val bmp = vm.currentPreviewBitmap ?: vm.currentOriginalBitmap
                        if (bmp != null) {
                            scope.launch(Dispatchers.IO) {
                                val out = File(context.cacheDir, "RayhanDoc_${System.currentTimeMillis()}.pdf")
                                PdfManagerEngine.imagesToPdf(listOf(bmp), out)
                                withContext(Dispatchers.Main) {
                                    vm.statusMessage = vm.t("PDF created: ${out.name}", "PDF তৈরি হয়েছে: ${out.name}")
                                }
                            }
                        } else {
                            vm.statusMessage = vm.t("Load an image first", "প্রথমে একটি ছবি লোড করুন")
                        }
                    }
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(vm.t("Convert Current Image to PDF", "বর্তমান ছবি PDF করুন"))
                }
            }

            item {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val bmp = vm.currentPreviewBitmap ?: vm.currentOriginalBitmap ?: return@OutlinedButton
                        scope.launch(Dispatchers.Default) {
                            val text = PdfManagerEngine.extractOcrTextOffline(bmp)
                            withContext(Dispatchers.Main) {
                                ocrResult = text.ifBlank { vm.t("No text detected", "কোনো টেক্সট পাওয়া যায়নি") }
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.TextFields, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(vm.t("Run Offline OCR (Text Extraction)", "অফলাইন OCR চালান"))
                }
            }

            if (ocrResult.isNotBlank()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(ocrResult, modifier = Modifier.padding(14.dp))
                    }
                }
            }
        }
    }
}

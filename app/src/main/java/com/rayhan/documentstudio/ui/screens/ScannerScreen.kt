package com.rayhan.documentstudio.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.model.CameraLensType
import com.rayhan.documentstudio.ui.navigation.Routes
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(vm: StudioViewModel, navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    var selectedLens by remember { mutableStateOf(CameraLensType.MAIN) }
    var flashEnabled by remember { mutableStateOf(false) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }

    LaunchedEffect(Unit) {
        if (!hasPermission) permLauncher.launch(Manifest.permission.CAMERA)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.t("Document Scanner", "ডকুমেন্ট স্ক্যানার")) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        flashEnabled = !flashEnabled
                        cameraControl?.enableTorch(flashEnabled)
                    }) {
                        Icon(
                            if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash"
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (!hasPermission) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text(vm.t("Grant Camera Permission", "ক্যামেরা অনুমতি দিন"))
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                // Lens selector
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CameraLensType.entries) { lens ->
                        FilterChip(
                            selected = selectedLens == lens,
                            onClick = { selectedLens = lens },
                            label = { Text(vm.t(lens.labelEn, lens.labelBn)) }
                        )
                    }
                }

                // CameraX Preview
                Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val cap = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                                    .build()
                                imageCapture = cap
                                val selector = if (selectedLens == CameraLensType.FRONT) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                                cameraProvider.unbindAll()
                                val cam = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, cap)
                                cameraControl = cam.cameraControl
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        }
                    )

                    // Zoom & Exposure quick controls
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Zoom ${String.format("%.1fx", zoomRatio)}", color = Color.White)
                            Slider(
                                value = zoomRatio,
                                onValueChange = {
                                    zoomRatio = it
                                    cameraControl?.setZoomRatio(it)
                                },
                                valueRange = 1f..5f,
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                exposureIndex = (exposureIndex - 1).coerceAtLeast(-4)
                                cameraControl?.setExposureCompensationIndex(exposureIndex)
                            }) {
                                Icon(Icons.Default.ExposureNeg1, contentDescription = "EV-", tint = Color.White)
                            }
                            FloatingActionButton(
                                onClick = {
                                    val file = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                                    val outOpts = ImageCapture.OutputFileOptions.Builder(file).build()
                                    imageCapture?.takePicture(
                                        outOpts,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                                                if (bmp != null) {
                                                    vm.loadBitmapIntoStudio(bmp)
                                                    navController.navigate(Routes.DOC_ENHANCE)
                                                }
                                            }
                                            override fun onError(exc: ImageCaptureException) {
                                                vm.statusMessage = exc.message
                                            }
                                        }
                                    )
                                }
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = "Capture")
                            }
                            IconButton(onClick = {
                                exposureIndex = (exposureIndex + 1).coerceAtMost(4)
                                cameraControl?.setExposureCompensationIndex(exposureIndex)
                            }) {
                                Icon(Icons.Default.ExposurePlus1, contentDescription = "EV+", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

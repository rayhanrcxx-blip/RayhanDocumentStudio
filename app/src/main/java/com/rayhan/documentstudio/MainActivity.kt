package com.rayhan.documentstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rayhan.documentstudio.model.EditorTool
import com.rayhan.documentstudio.ui.navigation.Routes
import com.rayhan.documentstudio.ui.screens.*
import com.rayhan.documentstudio.ui.theme.RayhanStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: StudioViewModel = viewModel()
            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(vm.statusMessage) {
                vm.statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    vm.statusMessage = null
                }
            }

            RayhanStudioTheme(darkTheme = vm.darkMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                                when (event.key) {
                                    Key.Z -> {
                                        if (event.isShiftPressed) vm.redo() else vm.undo()
                                        true
                                    }
                                    Key.J -> {
                                        vm.duplicateActiveLayer()
                                        true
                                    }
                                    Key.S -> {
                                        vm.saveCurrentProject("QuickSave_${System.currentTimeMillis()}", "EDITOR")
                                        true
                                    }
                                    Key.T -> {
                                        vm.activeTool = EditorTool.TRANSFORM
                                        true
                                    }
                                    Key.D -> {
                                        vm.activeTool = EditorTool.MOVE
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                ) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = Routes.HOME,
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable(Routes.HOME) { HomeScreen(vm, navController) }
                            composable(Routes.SCANNER) { ScannerScreen(vm, navController) }
                            composable(Routes.DOC_ENHANCE) { DocumentEnhanceScreen(vm, navController) }
                            composable(Routes.PHOTO_EDITOR) { PhotoEditorScreen(vm, navController) }
                            composable(Routes.PASSPORT) { PassportScreen(vm, navController) }
                            composable(Routes.A4_LAYOUT) { A4LayoutScreen(vm, navController) }
                            composable(Routes.PDF_TOOLS) { PdfToolsScreen(vm, navController) }
                            composable(Routes.SETTINGS) { SettingsScreen(vm, navController) }
                        }
                    }
                }
            }
        }
    }
}

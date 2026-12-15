package com.rayhan.documentstudio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.rayhan.documentstudio.StudioViewModel
import com.rayhan.documentstudio.ui.navigation.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: StudioViewModel, navController: NavController) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            vm.loadUriIntoStudio(it)
            navController.navigate(Routes.PHOTO_EDITOR)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = vm.t("Rayhan Document Studio", "রায়হান ডকুমেন্ট স্টুডিও"),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = vm.t("by Rayhan Hossein • Offline Studio", "রায়হান হোসেন • অফলাইন স্টুডিও"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioFeatureCard(
                        title = vm.t("Camera Scanner", "ক্যামেরা স্ক্যানার"),
                        subtitle = vm.t("Auto edge & multi-page", "অটো এজ ও মাল্টি-পেজ"),
                        icon = Icons.Default.DocumentScanner,
                        modifier = Modifier.weight(1f),
                        onClick = { navController.navigate(Routes.SCANNER) }
                    )
                    StudioFeatureCard(
                        title = vm.t("Gallery Import", "গ্যালারি ইমপোর্ট"),
                        subtitle = vm.t("Android Photo Picker", "ফটো পিকার"),
                        icon = Icons.Default.PhotoLibrary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioFeatureCard(
                        title = vm.t("Photo Editor", "ফটো এডিটর"),
                        subtitle = vm.t("Layers, Curves & Magic", "লেয়ার, কার্ভ ও ম্যাজিক"),
                        icon = Icons.Default.Tune,
                        modifier = Modifier.weight(1f),
                        onClick = { navController.navigate(Routes.PHOTO_EDITOR) }
                    )
                    StudioFeatureCard(
                        title = vm.t("Passport Maker", "পাসপোর্ট মেকার"),
                        subtitle = vm.t("ID photo & A4 print sheet", "ID ফটো ও A4 প্রিন্ট শিট"),
                        icon = Icons.Default.Badge,
                        modifier = Modifier.weight(1f),
                        onClick = { navController.navigate(Routes.PASSPORT) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioFeatureCard(
                        title = vm.t("A4 & Paper Studio", "A4 ও পেপার স্টুডিও"),
                        subtitle = vm.t("A3/A4/Letter • 300 DPI", "A3/A4/Letter • ৩০০ DPI"),
                        icon = Icons.Default.GridView,
                        modifier = Modifier.weight(1f),
                        onClick = { navController.navigate(Routes.A4_LAYOUT) }
                    )
                    StudioFeatureCard(
                        title = vm.t("PDF Manager", "PDF ম্যানেজার"),
                        subtitle = vm.t("Merge, Split, OCR, Lock", "মার্জ, স্প্লিট, OCR, লক"),
                        icon = Icons.Default.PictureAsPdf,
                        modifier = Modifier.weight(1f),
                        onClick = { navController.navigate(Routes.PDF_TOOLS) }
                    )
                }
            }

            item {
                Text(
                    text = vm.t("Recent Projects", "সাম্প্রতিক প্রজেক্ট"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (vm.recentProjects.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                vm.t(
                                    "No recent projects yet. Scan a document or import a photo to begin.",
                                    "এখনও কোনো প্রজেক্ট নেই। শুরু করতে ডকুমেন্ট স্ক্যান করুন বা ছবি ইমপোর্ট করুন।"
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                items(vm.recentProjects) { project ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { navController.navigate(Routes.PHOTO_EDITOR) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.InsertDriveFile, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(project.name, fontWeight = FontWeight.Medium)
                                Text(project.type, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

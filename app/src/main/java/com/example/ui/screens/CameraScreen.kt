package com.example.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.utils.ShareUtils
import com.example.viewmodel.CameraMode
import com.example.viewmodel.CameraViewModel
import java.io.File
import java.util.concurrent.Executor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onNavigateToGallery: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cameraMode by viewModel.cameraMode.collectAsState()
    val focalLength by viewModel.focalLength.collectAsState()
    val iso by viewModel.iso.collectAsState()
    val shutterSpeed by viewModel.shutterSpeed.collectAsState()
    val exposureMode by viewModel.exposureMode.collectAsState()
    val whiteBalance by viewModel.whiteBalance.collectAsState()
    val meteringMode by viewModel.meteringMode.collectAsState()
    val focusMode by viewModel.focusMode.collectAsState()
    val driveMode by viewModel.driveMode.collectAsState()
    val evCompensation by viewModel.evCompensation.collectAsState()
    val watermarkStyle by viewModel.watermarkStyle.collectAsState()
    val capturedPhotos by viewModel.capturedPhotos.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableStateOf(ImageCapture.FLASH_MODE_OFF) }
    var showGrid by remember { mutableStateOf(true) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showSonyProSettings by remember { mutableStateOf(false) }

    val imageCapture = remember { ImageCapture.Builder().build() }
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    val isSonyPro = cameraMode == CameraMode.SONY_PRO

    val primaryColor = when (cameraMode) {
        CameraMode.SONY_PRO -> Color(0xFFFF5500) // Sony Alpha Orange
        CameraMode.REALME_GT6 -> Color(0xFFF1C40F) // GT6 Gold/Yellow
        CameraMode.REALME_GT_NEO5 -> Color(0xFF00F0FF) // Neo5 Cyber Cyan
        CameraMode.PIXEL_AI -> Color(0xFF4285F4) // Pixel Blue
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val executor: Executor = ContextCompat.getMainExecutor(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val selector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()
                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                imageCapture
                            )
                        } catch (e: Exception) {
                            Log.e("CameraScreen", "Use case binding failed", e)
                        }
                    }, executor)
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("需要相機權限才能預覽與拍攝", color = Color.White)
            }
        }

        // Grid lines overlay
        if (showGrid) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.White.copy(alpha = 0.3f)))
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.White.copy(alpha = 0.3f)))
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.weight(1f).fillMaxWidth().border(0.5.dp, Color.White.copy(alpha = 0.3f)))
            }
        }

        // Sony Pro Electronic Leveler / Horizon indicator overlay
        if (isSonyPro) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.width(120.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(6.dp).background(primaryColor, CircleShape))
                    Box(modifier = Modifier.height(1.dp).width(80.dp).background(primaryColor))
                    Box(modifier = Modifier.size(6.dp).background(primaryColor, CircleShape))
                }
            }
        }

        // Top Control Bar (Sony Photo Pro Status Bar Style if SONY_PRO)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .background(if (isSonyPro) Color(0xCC000000) else Color.Transparent)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mode Badge Selector
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = primaryColor,
                    modifier = Modifier.clickable { showSettingsModal = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isSonyPro) "[$exposureMode] PHOTO PRO" else cameraMode.title,
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                    }
                }

                // Sony Pro Status Badges
                if (isSonyPro) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(2.dp), color = Color.DarkGray) {
                            Text("RAW+", color = primaryColor, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp), fontWeight = FontWeight.Bold)
                        }
                        Surface(shape = RoundedCornerShape(2.dp), color = Color.DarkGray) {
                            Text(focusMode, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                        }
                        Surface(shape = RoundedCornerShape(2.dp), color = Color.DarkGray) {
                            Text(whiteBalance, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                        }
                        Surface(shape = RoundedCornerShape(2.dp), color = Color.DarkGray) {
                            Text("SD1", color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isSonyPro) {
                        IconButton(onClick = { showSonyProSettings = !showSonyProSettings }) {
                            Icon(Icons.Default.Tune, contentDescription = "Pro Dials", tint = primaryColor)
                        }
                    }

                    IconButton(onClick = {
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                        imageCapture.flashMode = flashMode
                    }) {
                        Icon(
                            imageVector = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Default.FlashOn
                                ImageCapture.FLASH_MODE_AUTO -> Icons.Default.FlashAuto
                                else -> Icons.Default.FlashOff
                            },
                            contentDescription = "Flash",
                            tint = Color.White
                        )
                    }

                    IconButton(onClick = { showGrid = !showGrid }) {
                        Icon(
                            imageVector = if (showGrid) Icons.Default.GridOn else Icons.Default.GridOff,
                            contentDescription = "Grid",
                            tint = Color.White
                        )
                    }

                    IconButton(onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                            CameraSelector.LENS_FACING_FRONT
                        } else {
                            CameraSelector.LENS_FACING_BACK
                        }
                    }) {
                        Icon(Icons.Default.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
                    }
                }
            }

            // Focal Length & Quick Parameter Chips / Sony Dials Bar
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("24mm", "50mm", "85mm", "135mm").forEach { focal ->
                    FilterChip(
                        selected = focalLength == focal,
                        onClick = { viewModel.setFocalLength(focal) },
                        label = { Text(focal) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = primaryColor,
                            selectedLabelColor = if (isSonyPro) Color.White else Color.Black,
                            containerColor = Color.Black.copy(alpha = 0.6f),
                            labelColor = Color.White
                        )
                    )
                }

                FilterChip(
                    selected = false,
                    onClick = {
                        val nextIso = if (iso == 100) 400 else if (iso == 400) 1600 else if (iso == 1600) 6400 else 100
                        viewModel.setIso(nextIso)
                    },
                    label = { Text("ISO $iso") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        labelColor = Color.White
                    )
                )

                FilterChip(
                    selected = false,
                    onClick = {
                        val speeds = listOf("1/4000s", "1/1000s", "1/250s", "1/60s", "1/4s")
                        val nextIdx = (speeds.indexOf(shutterSpeed) + 1) % speeds.size
                        viewModel.setShutterSpeed(speeds[nextIdx])
                    },
                    label = { Text(shutterSpeed) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        labelColor = Color.White
                    )
                )

                if (isSonyPro) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val evs = listOf(-1.0f, -0.5f, 0.0f, 0.5f, 1.0f)
                            val nextEv = evs[(evs.indexOf(evCompensation) + 1) % evs.size]
                            viewModel.setEvCompensation(nextEv)
                        },
                        label = { Text("EV $evCompensation") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.Black.copy(alpha = 0.6f),
                            labelColor = Color.White
                        )
                    )
                }
            }
        }

        // Sony Pro Advanced Dials Panel overlay
        if (showSonyProSettings && isSonyPro) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Sony Alpha Photo Pro 控制面板", color = primaryColor, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        IconButton(onClick = { showSonyProSettings = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Divider(color = Color.DarkGray)

                    // Exposure Mode Selector
                    Text("拍攝模式 (Exposure Mode)", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("M", "S", "P", "AUTO").forEach { mode ->
                            FilterChip(
                                selected = exposureMode == mode,
                                onClick = { viewModel.setExposureMode(mode) },
                                label = { Text(mode) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.DarkGray,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    // White Balance
                    Text("白平衡 (White Balance)", color = Color.White, fontSize = 14.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AWB", "日光", "陰天", "鎢絲燈", "螢光燈").forEach { wb ->
                            FilterChip(
                                selected = whiteBalance == wb,
                                onClick = { viewModel.setWhiteBalance(wb) },
                                label = { Text(wb) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.DarkGray,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    // Focus Mode
                    Text("對焦模式 (Focus Mode)", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AF-S", "AF-C", "DMF", "MF").forEach { fm ->
                            FilterChip(
                                selected = focusMode == fm,
                                onClick = { viewModel.setFocusMode(fm) },
                                label = { Text(fm) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.DarkGray,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    // Metering Mode
                    Text("測光模式 (Metering)", color = Color.White, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("多重測光", "中央重點", "重點測光").forEach { mm ->
                            FilterChip(
                                selected = meteringMode == mm,
                                onClick = { viewModel.setMeteringMode(mm) },
                                label = { Text(mm) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = primaryColor,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.DarkGray,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showSonyProSettings = false },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                    ) {
                        Text("確認設定", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Bottom Bar & Shutter
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Gallery Thumbnail / System Gallery Opener button
                val lastPhoto = capturedPhotos.firstOrNull()
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(2.dp, primaryColor, CircleShape)
                        .clickable {
                            ShareUtils.openSystemGallery(context)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (lastPhoto != null) {
                        AsyncImage(
                            model = lastPhoto,
                            contentDescription = "Last Photo",
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", tint = Color.White)
                    }
                }

                // Shutter Button (Sony Pro textured orange button style)
                Button(
                    onClick = {
                        val photoFile = File(context.filesDir, "Pictures").apply { if (!exists()) mkdirs() }
                        val targetFile = File(photoFile, "temp_${System.currentTimeMillis()}.jpg")
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(targetFile).build()

                        imageCapture.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    val savedUri = output.savedUri ?: Uri.fromFile(targetFile)
                                    val bitmap = android.provider.MediaStore.Images.Media.getBitmap(
                                        context.contentResolver,
                                        savedUri
                                    )
                                    viewModel.saveAndProcessCapturedPhoto(bitmap) { savedFile ->
                                        Toast.makeText(context, if (isSonyPro) "Sony Alpha 專業快門拍攝成功" else "拍攝成功已加浮水印", Toast.LENGTH_SHORT).show()
                                        if (targetFile.exists()) targetFile.delete()
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Toast.makeText(context, "拍攝失敗: ${exception.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                    },
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .border(3.dp, if (isSonyPro) Color.Black else Color.DarkGray, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSonyPro) {
                            Text("AF-ON", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // In-App Gallery Viewer Button
                IconButton(
                    onClick = onNavigateToGallery,
                    modifier = Modifier
                        .size(54.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .border(1.dp, primaryColor, CircleShape)
                ) {
                    Icon(Icons.Default.Collections, contentDescription = "In-App Gallery", tint = primaryColor)
                }
            }
        }

        // Settings / Mode Selection Modal
        if (showSettingsModal) {
            AlertDialog(
                onDismissRequest = { showSettingsModal = false },
                title = { Text("選擇相機專屬模式") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CameraMode.values().forEach { mode ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setCameraMode(mode)
                                        showSettingsModal = false
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (cameraMode == mode) primaryColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(mode.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(mode.badge, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("浮水印樣式設定", fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Sony 官方專業浮水印", "realme 官方浮水印", "Pixel AI 標籤", "無浮水印").forEach { style ->
                                FilterChip(
                                    selected = watermarkStyle == style,
                                    onClick = { viewModel.setWatermarkStyle(style) },
                                    label = { Text(style) }
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSettingsModal = false }) {
                        Text("確定")
                    }
                }
            )
        }
    }
}

package com.example.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.utils.ShareUtils
import com.example.viewmodel.AiEnhanceState
import com.example.viewmodel.CameraViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: CameraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val capturedPhotos by viewModel.capturedPhotos.collectAsState()
    val aiState by viewModel.aiState.collectAsState()

    var selectedPhoto by remember { mutableStateOf<File?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("相簿與分享中心") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Designated default gallery opener button
                    TextButton(onClick = { ShareUtils.openSystemGallery(context) }) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("開啟系統相簿")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (capturedPhotos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ImageNotSupported, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("尚無拍攝相片，快去拍一張吧！", color = Color.Gray)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(capturedPhotos) { file ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedPhoto = file }
                        ) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Captured Photo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Detail / Share & AI Modal
            if (selectedPhoto != null) {
                val file = selectedPhoto!!
                AlertDialog(
                    onDismissRequest = {
                        selectedPhoto = null
                        viewModel.resetAiState()
                    },
                    title = { Text("相片選項與快速分享") },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                AsyncImage(
                                    model = file,
                                    contentDescription = "Selected Photo",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Quick Sharing Buttons for LINE, FB, Telegram
                            Text("一鍵快速分享至社群", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Button(
                                    onClick = { ShareUtils.shareToLine(context, file) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C300))
                                ) {
                                    Text("LINE", color = Color.White)
                                }
                                Button(
                                    onClick = { ShareUtils.shareToFacebook(context, file) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2))
                                ) {
                                    Text("Facebook", color = Color.White)
                                }
                                Button(
                                    onClick = { ShareUtils.shareToTelegram(context, file) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9))
                                ) {
                                    Text("Telegram", color = Color.White)
                                }
                            }

                            Divider()

                            // Pixel AI Algorithmic Enhancement Button
                            Button(
                                onClick = {
                                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                                    if (bitmap != null) {
                                        viewModel.analyzePhotoWithPixelAi(bitmap)
                                    } else {
                                        Toast.makeText(context, "無法讀取圖片", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pixel AI 智慧演算法分析與升級")
                            }

                            when (aiState) {
                                is AiEnhanceState.Loading -> {
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Text("Pixel AI 正在深度分析光影與人像演算法...", fontSize = 12.sp, color = Color.Gray)
                                }
                                is AiEnhanceState.Success -> {
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                        Text(
                                            text = (aiState as AiEnhanceState.Success).description,
                                            modifier = Modifier.padding(8.dp),
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                                is AiEnhanceState.Error -> {
                                    Text(
                                        text = "錯誤: ${(aiState as AiEnhanceState.Error).message}",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                                else -> {}
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            selectedPhoto = null
                            viewModel.resetAiState()
                        }) {
                            Text("關閉")
                        }
                    }
                )
            }
        }
    }
}

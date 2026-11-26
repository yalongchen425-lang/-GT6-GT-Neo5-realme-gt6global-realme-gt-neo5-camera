package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.Firebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CameraMode(val title: String, val badge: String) {
    SONY_PRO("Sony 專業攝影 (Alpha Photo Pro)", "Exmor T / S-Cinetone"),
    REALME_GT6("realme GT6 街頭攝影", "50MP LYT-808"),
    REALME_GT_NEO5("realme GT Neo5 脈衝電競", "240W NITRO"),
    PIXEL_AI("Pixel 智慧演算法", "Real Tone AI")
}

sealed interface AiEnhanceState {
    data object Idle : AiEnhanceState
    data object Loading : AiEnhanceState
    data class Success(val description: String) : AiEnhanceState
    data class Error(val message: String) : AiEnhanceState
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    private val _cameraMode = MutableStateFlow(CameraMode.SONY_PRO)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _focalLength = MutableStateFlow("24mm")
    val focalLength: StateFlow<String> = _focalLength.asStateFlow()

    private val _iso = MutableStateFlow(100)
    val iso: StateFlow<Int> = _iso.asStateFlow()

    private val _shutterSpeed = MutableStateFlow("1/1000s")
    val shutterSpeed: StateFlow<String> = _shutterSpeed.asStateFlow()

    // Sony Alpha Photo Pro advanced settings
    private val _exposureMode = MutableStateFlow("M")
    val exposureMode: StateFlow<String> = _exposureMode.asStateFlow()

    private val _whiteBalance = MutableStateFlow("AWB")
    val whiteBalance: StateFlow<String> = _whiteBalance.asStateFlow()

    private val _meteringMode = MutableStateFlow("多重測光")
    val meteringMode: StateFlow<String> = _meteringMode.asStateFlow()

    private val _focusMode = MutableStateFlow("AF-S")
    val focusMode: StateFlow<String> = _focusMode.asStateFlow()

    private val _driveMode = MutableStateFlow("單張拍攝")
    val driveMode: StateFlow<String> = _driveMode.asStateFlow()

    private val _evCompensation = MutableStateFlow(0.0f)
    val evCompensation: StateFlow<Float> = _evCompensation.asStateFlow()

    private val _filterStyle = MutableStateFlow("S-Cinetone / Pro")
    val filterStyle: StateFlow<String> = _filterStyle.asStateFlow()

    private val _watermarkStyle = MutableStateFlow("Sony 官方專業浮水印")
    val watermarkStyle: StateFlow<String> = _watermarkStyle.asStateFlow()

    private val _capturedPhotos = MutableStateFlow<List<File>>(emptyList())
    val capturedPhotos: StateFlow<List<File>> = _capturedPhotos.asStateFlow()

    private val _aiState = MutableStateFlow<AiEnhanceState>(AiEnhanceState.Idle)
    val aiState: StateFlow<AiEnhanceState> = _aiState.asStateFlow()

    private val generativeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    init {
        loadPhotos()
    }

    fun setCameraMode(mode: CameraMode) {
        _cameraMode.value = mode
        when (mode) {
            CameraMode.SONY_PRO -> {
                _filterStyle.value = "S-Cinetone / Pro"
                _watermarkStyle.value = "Sony 官方專業浮水印"
            }
            CameraMode.REALME_GT6 -> {
                _filterStyle.value = "街頭高對比 / Street"
                _watermarkStyle.value = "realme 官方浮水印"
            }
            CameraMode.REALME_GT_NEO5 -> {
                _filterStyle.value = "賽博朋克 / Cyberpunk"
                _watermarkStyle.value = "realme 官方浮水印"
            }
            CameraMode.PIXEL_AI -> {
                _filterStyle.value = "Pixel Real Tone"
                _watermarkStyle.value = "Pixel AI 標籤"
            }
        }
    }

    fun setFocalLength(focal: String) {
        _focalLength.value = focal
    }

    fun setIso(iso: Int) {
        _iso.value = iso
    }

    fun setShutterSpeed(speed: String) {
        _shutterSpeed.value = speed
    }

    fun setExposureMode(mode: String) {
        _exposureMode.value = mode
    }

    fun setWhiteBalance(wb: String) {
        _whiteBalance.value = wb
    }

    fun setMeteringMode(metering: String) {
        _meteringMode.value = metering
    }

    fun setFocusMode(focus: String) {
        _focusMode.value = focus
    }

    fun setDriveMode(drive: String) {
        _driveMode.value = drive
    }

    fun setEvCompensation(ev: Float) {
        _evCompensation.value = ev
    }

    fun setFilterStyle(style: String) {
        _filterStyle.value = style
    }

    fun setWatermarkStyle(style: String) {
        _watermarkStyle.value = style
    }

    fun loadPhotos() {
        viewModelScope.launch {
            val dir = File(getApplication<Application>().filesDir, "Pictures")
            if (!dir.exists()) dir.mkdirs()
            val files = dir.listFiles { file -> file.extension.lowercase() == "jpg" }
                ?.sortedByDescending { it.lastModified() } ?: emptyList()
            _capturedPhotos.value = files
        }
    }

    fun saveAndProcessCapturedPhoto(rawBitmap: Bitmap, onSaved: (File) -> Unit) {
        viewModelScope.launch {
            try {
                val processedBitmap = applyWatermarkAndExif(rawBitmap)
                val dir = File(getApplication<Application>().filesDir, "Pictures")
                if (!dir.exists()) dir.mkdirs()

                val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val modePrefix = when (_cameraMode.value) {
                    CameraMode.SONY_PRO -> "Sony_Alpha_Pro"
                    CameraMode.REALME_GT6 -> "GT6_Street"
                    CameraMode.REALME_GT_NEO5 -> "GTNeo5_Nitro"
                    CameraMode.PIXEL_AI -> "Pixel_AI"
                }
                val file = File(dir, "IMG_${modePrefix}_${timeStamp}.jpg")
                FileOutputStream(file).use { out ->
                    processedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                processedBitmap.recycle()
                loadPhotos()
                onSaved(file)
            } catch (e: Exception) {
                Log.e("CameraVM", "Failed to save photo", e)
            }
        }
    }

    private fun applyWatermarkAndExif(source: Bitmap): Bitmap {
        val width = source.width
        val height = source.height
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(source, 0f, 0f, null)

        val watermarkType = _watermarkStyle.value
        if (watermarkType == "無浮水印") return result

        val paint = Paint().apply {
            color = Color.WHITE
            textSize = height * 0.022f
            isAntiAlias = true
            setShadowLayer(4f, 2f, 2f, Color.BLACK)
        }

        val subPaint = Paint().apply {
            color = Color.parseColor("#CCCCCC")
            textSize = height * 0.015f
            isAntiAlias = true
            setShadowLayer(3f, 1f, 1f, Color.BLACK)
        }

        val dateStr = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault()).format(Date())
        val modelText = when (_cameraMode.value) {
            CameraMode.SONY_PRO -> "SHOT ON SONY ALPHA • EXMOR T S-CINETONE"
            CameraMode.REALME_GT6 -> "SHOT ON REALME GT6 • 50MP LYT-808"
            CameraMode.REALME_GT_NEO5 -> "SHOT ON REALME GT NEO 5 • 240W NITRO"
            CameraMode.PIXEL_AI -> "SHOT ON GOOGLE PIXEL • REAL TONE AI"
        }
        val exifText = if (_cameraMode.value == CameraMode.SONY_PRO) {
            "[_${_exposureMode.value}_] Focal: ${_focalLength.value} | ISO: ${_iso.value} | Shutter: ${_shutterSpeed.value} | WB: ${_whiteBalance.value} | EV: ${_evCompensation.value} | $dateStr"
        } else {
            "Focal: ${_focalLength.value} | ISO: ${_iso.value} | Shutter: ${_shutterSpeed.value} | $dateStr"
        }

        val padding = width * 0.04f
        val yStart = height - padding * 2.2f

        canvas.drawText(modelText, padding, yStart, paint)
        canvas.drawText(exifText, padding, yStart + height * 0.025f, subPaint)

        return result
    }

    fun analyzePhotoWithPixelAi(bitmap: Bitmap) {
        viewModelScope.launch {
            _aiState.value = AiEnhanceState.Loading
            try {
                val response = withTimeout(60_000L) {
                    generativeModel.generateContent(
                        content {
                            image(bitmap)
                            text("Analyze this photo as a Google Pixel photography expert. Provide 3 professional enhancement suggestions (lighting, tone, composition) and a poetic rating in Traditional Chinese.")
                        }
                    )
                }
                val text = response.text ?: "無法取得 AI 建議"
                _aiState.value = AiEnhanceState.Success(text)
            } catch (e: Exception) {
                Log.e("CameraVM", "AI analysis failed", e)
                _aiState.value = AiEnhanceState.Error(e.localizedMessage ?: "AI 分析失敗")
            }
        }
    }

    fun resetAiState() {
        _aiState.value = AiEnhanceState.Idle
    }
}

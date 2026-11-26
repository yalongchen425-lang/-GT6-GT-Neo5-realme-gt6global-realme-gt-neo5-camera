package com.example.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object ShareUtils {

    fun shareToApp(context: Context, imageFile: File, packageName: String, appName: String) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                setPackage(packageName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // If specific app is not installed, fallback to general share sheet
            Toast.makeText(context, "$appName 未安裝，改用通用分享", Toast.LENGTH_SHORT).show()
            shareGeneral(context, imageFile)
        }
    }

    fun shareToLine(context: Context, imageFile: File) {
        shareToApp(context, imageFile, "jp.naver.line.android", "LINE")
    }

    fun shareToFacebook(context: Context, imageFile: File) {
        shareToApp(context, imageFile, "com.facebook.katana", "Facebook")
    }

    fun shareToTelegram(context: Context, imageFile: File) {
        shareToApp(context, imageFile, "org.telegram.messenger", "Telegram")
    }

    fun shareGeneral(context: Context, imageFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享相片至"))
    }

    fun openSystemGallery(context: Context) {
        try {
            // Intent to open default system gallery app
            val intent = Intent(Intent.ACTION_VIEW).apply {
                type = "image/*"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            try {
                val galleryIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_APP_GALLERY)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(galleryIntent)
            } catch (e2: Exception) {
                Toast.makeText(context, "無法開啟系統相簿，請至內建相簿瀏覽", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

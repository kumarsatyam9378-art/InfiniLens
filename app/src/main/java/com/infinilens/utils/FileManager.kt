package com.infinilens.utils

import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileManager {

    private const val PHOTO_DIR = "InfiniLens"
    private const val RAW_DIR = "InfiniLens/RAW"
    private val DATE_FORMAT = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    fun getPhotoOutputFile(context: Context): File {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            PHOTO_DIR
        )
        dir.mkdirs()
        return File(dir, "INFINILENS_${DATE_FORMAT.format(Date())}.jpg")
    }

    fun getRawOutputFile(context: Context): File {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            RAW_DIR
        )
        dir.mkdirs()
        return File(dir, "INFINILENS_RAW_${DATE_FORMAT.format(Date())}.dng")
    }

    fun getVideoOutputFile(context: Context): File {
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
            PHOTO_DIR
        )
        dir.mkdirs()
        return File(dir, "INFINILENS_VID_${DATE_FORMAT.format(Date())}.mp4")
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
        else -> "%.1f GB".format(bytes.toFloat() / (1024 * 1024 * 1024))
    }
}

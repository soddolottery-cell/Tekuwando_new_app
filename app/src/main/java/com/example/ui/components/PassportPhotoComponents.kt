package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.network.JsonParsers
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyElevated
import com.example.ui.theme.PureWhite
import java.io.ByteArrayOutputStream

const val MAX_PASSPORT_PHOTO_BYTES = 5 * 1024 * 1024

sealed interface PassportImageReadResult {
    data class Success(val fileName: String, val mimeType: String, val bytes: ByteArray) : PassportImageReadResult
    data class Error(val message: String) : PassportImageReadResult
}

fun readPassportImageUri(context: Context, uri: Uri): PassportImageReadResult {
    return runCatching {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.substringBefore(";")?.trim()?.lowercase() ?: "image/jpeg"
        if (rawMime.contains("pdf") || rawMime.contains("svg")) {
            return PassportImageReadResult.Error("Select a JPG, PNG, or WEBP photo.")
        }

        var fileName = "passport_${System.currentTimeMillis()}.jpg"
        var declaredSize = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                }
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    declaredSize = cursor.getLong(sizeIdx)
                }
            }
        }

        if (declaredSize > 20 * 1024 * 1024) {
            return PassportImageReadResult.Error("Image is too large. Choose a photo under 5 MB.")
        }

        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return PassportImageReadResult.Error("Could not read selected photo.")

        if (rawBytes.isEmpty()) {
            return PassportImageReadResult.Error("Selected photo is empty.")
        }

        // Normalize/resize oversized gallery images to crisp passport resolution (~720px max side)
        val compressed = compressPassportBitmapIfPossible(rawBytes)
        val finalBytes: ByteArray
        val finalMime: String
        val finalName: String

        if (compressed != null) {
            finalBytes = compressed
            finalMime = "image/jpeg"
            finalName = fileName.substringBeforeLast('.') + ".jpg"
        } else {
            val normalizedMime = if (rawMime == "image/jpg") "image/jpeg" else rawMime
            if (normalizedMime !in setOf("image/jpeg", "image/png", "image/webp")) {
                return PassportImageReadResult.Error("Only JPG, PNG, or WEBP photos are supported.")
            }
            if (rawBytes.size > MAX_PASSPORT_PHOTO_BYTES) {
                return PassportImageReadResult.Error("Passport photo must be 5 MB or smaller.")
            }
            finalBytes = rawBytes
            finalMime = normalizedMime
            finalName = fileName
        }

        if (finalBytes.size > MAX_PASSPORT_PHOTO_BYTES) {
            return PassportImageReadResult.Error("Passport photo must be 5 MB or smaller.")
        }

        PassportImageReadResult.Success(finalName, finalMime, finalBytes)
    }.getOrElse {
        PassportImageReadResult.Error("Could not read selected photo.")
    }
}

private fun compressPassportBitmapIfPossible(rawBytes: ByteArray): ByteArray? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val maxDim = 720
        var sampleSize = 1
        while ((bounds.outWidth / sampleSize) > maxDim * 2 || (bounds.outHeight / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return null

        val scale = minOf(
            1f,
            maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        )
        val scaled = if (scale < 1f) {
            val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        scaled.recycle()
        out.toByteArray()
    }.getOrNull()
}

fun decodeDataImageBitmap(photoUrl: String): ImageBitmap? {
    if (!photoUrl.startsWith("data:image/", ignoreCase = true)) return null
    val base64Part = photoUrl.substringAfter("base64,", missingDelimiterValue = "")
    if (base64Part.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64Part, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun PassportPhotoFrame(
    fullName: String,
    photoUrl: String,
    modifier: Modifier = Modifier,
    width: Dp = 76.dp,
    cornerRadius: Dp = 12.dp,
    borderColor: Color = GoldPrimary.copy(alpha = 0.85f),
    isUploading: Boolean = false,
    showCameraBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val resolvedUrl = remember(photoUrl) { JsonParsers.normalizePhotoUrl(photoUrl) }
    val dataBitmap = remember(resolvedUrl) { decodeDataImageBitmap(resolvedUrl) }
    val initials = remember(fullName) {
        fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "BT" }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .width(width)
        .aspectRatio(3f / 4f)
        .clip(shape)
        .background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(NavyElevated, NavyDeep)
            )
        )
        .border(1.dp, borderColor, shape)
        .let { m -> if (onClick != null) m.clickable(enabled = !isUploading, onClick = onClick) else m }

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        when {
            dataBitmap != null -> {
                Image(
                    bitmap = dataBitmap,
                    contentDescription = "$fullName passport photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            resolvedUrl.isNotBlank() -> {
                AsyncImage(
                    model = resolvedUrl,
                    contentDescription = "$fullName passport photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "$fullName passport photo placeholder",
                            tint = GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PureWhite.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (isUploading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NavyDeep.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = GoldBright,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else if (showCameraBadge) {
            Surface(
                shape = CircleShape,
                color = GoldPrimary,
                border = BorderStroke(1.5.dp, NavyDeep),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .size(24.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = NavyDeep,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

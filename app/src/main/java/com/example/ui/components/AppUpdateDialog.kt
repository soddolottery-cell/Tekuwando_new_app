package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class AvailableAppUpdate(
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

@Composable
fun AppUpdateDialog() {
    val context = LocalContext.current
    var update by remember { mutableStateOf<AvailableAppUpdate?>(null) }
    var dismissedVersion by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        update = withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL("https://api.github.com/repos/soddolottery-cell/Tekuwando_new_app/releases/latest")
                    .openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Biruk-Taekwondo-Android")
                }
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val tag = json.optString("tag_name").removePrefix("v")
                    val current = BuildConfig.VERSION_NAME
                    val newer = tag.split(".").map { it.toIntOrNull() ?: 0 }
                    val installed = current.split(".").map { it.toIntOrNull() ?: 0 }
                    val isNewer = (0 until maxOf(newer.size, installed.size)).firstNotNullOfOrNull { i ->
                        val a = newer.getOrElse(i) { 0 }
                        val b = installed.getOrElse(i) { 0 }
                        if (a != b) a > b else null
                    } ?: false
                    val apk = json.getJSONArray("assets").let { assets ->
                        (0 until assets.length()).map { assets.getJSONObject(it) }
                            .firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                    }
                    if (isNewer && apk != null) AvailableAppUpdate(
                        versionName = tag,
                        apkUrl = apk.getString("browser_download_url"),
                        notes = json.optString("body").take(500)
                    ) else null
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }
    }

    val available = update ?: return
    if (dismissedVersion == available.versionName) return

    AlertDialog(
        onDismissRequest = { dismissedVersion = available.versionName },
        title = { Text("New academy app update") },
        text = {
            androidx.compose.foundation.layout.Column {
                Text("Version ${available.versionName} is available.")
                if (available.notes.isNotBlank()) {
                    Text(available.notes, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "After downloading, Android will ask you to confirm installation.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(available.apkUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
                dismissedVersion = available.versionName
            }) { Text("Download update") }
        },
        dismissButton = {
            TextButton(onClick = { dismissedVersion = available.versionName }) {
                Text("Later")
            }
        }
    )
}

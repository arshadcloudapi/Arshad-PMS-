package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

object ApkAnalyzer {

    suspend fun inspectAndStoreApk(context: Context, uri: Uri): Result<ApkInspectionResult> =
        withContext(Dispatchers.IO) {
            try {
                val appContext = context.applicationContext
                val contentResolver = appContext.contentResolver
                var resolvedName = "sanam-ai-update.apk"
                var resolvedSize = 0L

                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            resolvedName = cursor.getString(nameIdx) ?: resolvedName
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            resolvedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

                val safeFileName = resolvedName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val apkDir = File(appContext.filesDir, "protected_apks").apply { mkdirs() }
                val outFile = File(apkDir, "${System.currentTimeMillis()}_$safeFileName")

                val digest = MessageDigest.getInstance("SHA-256")
                var bytesCopied = 0L

                contentResolver.openInputStream(uri)?.use { input ->
                    outFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            bytesCopied += read
                        }
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected APK file."))

                val finalSize = if (bytesCopied > 0) bytesCopied else resolvedSize
                val sha256Hex = digest.digest().joinToString("") { "%02x".format(it) }

                var pkgName: String? = null
                var verName: String? = null
                var verCode: Long? = null

                try {
                    val pm = appContext.packageManager
                    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageArchiveInfo(
                            outFile.absolutePath,
                            PackageManager.PackageInfoFlags.of(0)
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageArchiveInfo(outFile.absolutePath, 0)
                    }
                    if (pkgInfo != null) {
                        pkgName = pkgInfo.packageName
                        verName = pkgInfo.versionName
                        verCode = PackageInfoCompat.getLongVersionCode(pkgInfo)
                    }
                } catch (_: Exception) {
                    // Non-APK or unparseable manifest still retains verified SHA-256 & byte size
                }

                Result.success(
                    ApkInspectionResult(
                        fileName = safeFileName,
                        sizeBytes = finalSize,
                        sha256Checksum = sha256Hex,
                        detectedPackageName = pkgName,
                        detectedVersionName = verName,
                        detectedVersionCode = verCode,
                        localProtectedPath = outFile.absolutePath
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    fun openHttpsReleaseLink(context: Context, httpsUrl: String): Boolean {
        if (!httpsUrl.startsWith("https://")) return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(httpsUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) "%.2f MB".format(mb) else "%.1f KB".format(kb)
    }
}

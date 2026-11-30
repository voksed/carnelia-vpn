package com.carnelia.vpn.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.carnelia.vpn.BuildConfig
import java.io.File

/**
 * Hands the installed APK to another person when there is nowhere to download it from.
 * The build ships a single ABI (arm64-v8a), so the file only installs on 64-bit ARM devices.
 */
object AppShare {

    private const val ABI = "arm64-v8a"

    /** Starts the share sheet; returns false when the installation is split into several APKs. */
    fun shareInstalledApk(context: Context): Boolean {
        val info = context.applicationInfo
        if (!info.splitSourceDirs.isNullOrEmpty()) return false

        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "ChimeraWire-${BuildConfig.VERSION_NAME}-$ABI.apk")
        File(info.sourceDir).copyTo(target, overwrite = true)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null))
        return true
    }
}

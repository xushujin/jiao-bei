package com.jiaobei.app.update

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File

/** Hands a verified APK to Android's package installer through FileProvider. */
object UpdateInstaller {
    const val APK_MIME_TYPE: String = "application/vnd.android.package-archive"

    sealed interface LaunchResult {
        data object Launched : LaunchResult
        data object NeedsPermission : LaunchResult
        data class Failed(val message: String) : LaunchResult
    }

    fun canRequestPackageInstalls(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context): Boolean = try {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri(),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    fun install(activity: Activity, apkFile: File): LaunchResult {
        if (!canRequestPackageInstalls(activity)) {
            return if (openInstallPermissionSettings(activity)) {
                LaunchResult.NeedsPermission
            } else {
                LaunchResult.Failed("无法打开“安装未知应用”设置页")
            }
        }
        return try {
            val uri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(intent)
            LaunchResult.Launched
        } catch (error: Exception) {
            LaunchResult.Failed("无法打开系统安装器：${error.message ?: error.javaClass.simpleName}")
        }
    }
}
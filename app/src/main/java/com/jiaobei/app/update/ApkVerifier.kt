package com.jiaobei.app.update

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import com.jiaobei.app.core.update.Sha256
import java.io.File
import java.security.MessageDigest

sealed interface ApkVerification {
    data object Valid : ApkVerification
    data class Invalid(val reason: String) : ApkVerification
}

/**
 * Verifies a downloaded APK before the system installer is allowed to see it:
 * package name, higher version code, and signer certificate matching the installed app.
 */
class ApkVerifier(
    context: Context,
) {
    private val appContext = context.applicationContext

    fun verify(
        apkFile: File,
        expectedPackage: String,
        currentVersionCode: Long,
    ): ApkVerification {
        if (!apkFile.isFile || apkFile.length() == 0L) {
            return ApkVerification.Invalid("更新包不存在或为空")
        }
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val archive = try {
            appContext.packageManager.getPackageArchiveInfo(apkFile.absolutePath, flags)
        } catch (_: Exception) {
            null
        } ?: return ApkVerification.Invalid("无法解析更新包（APK 格式无效）")

        if (archive.packageName != expectedPackage) {
            return ApkVerification.Invalid("更新包应用 ID 与当前应用不一致")
        }
        if (archive.longVersionCode <= currentVersionCode) {
            return ApkVerification.Invalid("更新包版本不高于当前已安装版本")
        }
        val newDigests = signerDigests(archive.signingInfo)
            ?: return ApkVerification.Invalid("更新包缺少有效签名")

        val currentInfo = try {
            appContext.packageManager.getPackageInfo(appContext.packageName, flags)
        } catch (_: PackageManager.NameNotFoundException) {
            return ApkVerification.Invalid("无法读取当前应用签名")
        }
        val currentDigests = signerDigests(currentInfo.signingInfo)
            ?: return ApkVerification.Invalid("无法读取当前应用签名")
        if (newDigests != currentDigests) {
            return ApkVerification.Invalid("更新包签名与当前应用不一致，已拒绝安装")
        }
        return ApkVerification.Valid
    }

    private fun signerDigests(info: SigningInfo?): Set<String>? {
        val signers = info?.apkContentsSigners ?: return null
        if (signers.isEmpty()) return null
        return signers.map { signature ->
            val digest = MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
            Sha256.toHex(digest)
        }.toSet()
    }
}
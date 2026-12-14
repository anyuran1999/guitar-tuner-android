package com.xtgxiso.guitartuner.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

/**
 * 应用完整性校验：核对运行时签名证书指纹与官方发布证书是否一致。
 *
 * 作用：应用若被他人反编译、植入恶意代码后重新签名分发，签名证书必然改变，
 * 本校验会检测到并拒绝进入调音功能，防止冒名应用窃取麦克风或误导用户。
 *
 * 局限：这是「提高门槛」而非绝对防护。专业逆向者可以修改字节码绕过校验，
 * 但它能挡住绝大多数自动化重打包和冒名分发，且不会带来任何联网行为。
 */
object AppIntegrity {

    /** 官方发布证书 SHA-256 指纹（取自 signing/guitartuner.jks，签名 alias=tuner） */
    private val OFFICIAL_SHA256 = "B3CEFDC23F5808EC3B700F027280FCB98BBCC8C7FC6B21A471B6E0BA9EB7A222"

    /**
     * 校验当前安装包的签名是否与官方证书一致。
     * @return true=官方签名；false=签名不符或无法获取签名
     */
    fun isOfficialSignature(context: Context): Boolean {
        return try {
            val pm = context.packageManager
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            }

            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }

            if (signatures.isNullOrEmpty()) return false

            // 只要有一个签名与官方指纹一致即视为官方包（兼容未来轮换证书场景）
            signatures.any { sig ->
                val digest = MessageDigest.getInstance("SHA-256").digest(sig.toByteArray())
                digest.joinToString("") { "%02X".format(it) } == OFFICIAL_SHA256
            }
        } catch (e: Exception) {
            // 任何异常（签名获取失败、证书解析失败）一律按非官方处理，fail-closed
            false
        }
    }
}

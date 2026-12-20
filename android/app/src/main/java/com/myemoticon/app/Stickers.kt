package com.myemoticon.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import java.io.File

/** 앱이 만든 이모티콘 PNG 파일 보관소. 앱 화면과 키보드가 같이 씀. */
object Stickers {
    fun dir(ctx: Context) = File(ctx.filesDir, "stickers").apply { mkdirs() }

    /** 최신 것이 앞에 오도록 */
    fun list(ctx: Context): List<File> =
        dir(ctx).listFiles { f -> f.extension == "png" }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun file(ctx: Context, id: String) = File(dir(ctx), "${id.filter { it.isLetterOrDigit() }}.png")

    fun save(ctx: Context, id: String, b64: String) {
        file(ctx, id).writeBytes(Base64.decode(b64, Base64.DEFAULT))
    }

    fun uri(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)

    /** 공유·복사용 임시 파일 */
    fun temp(ctx: Context, name: String, b64: String): File {
        val d = File(ctx.cacheDir, "share").apply { mkdirs() }
        val safe = name.filter { it.isLetterOrDigit() || it == '-' }.ifEmpty { "emoticon" }
        return File(d, "$safe.png").apply { writeBytes(Base64.decode(b64, Base64.DEFAULT)) }
    }

    fun shareIntent(ctx: Context, f: File): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri(ctx, f))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "이모티콘 보내기").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun copy(ctx: Context, f: File) {
        val cm = ctx.getSystemService(ClipboardManager::class.java)
        cm.setPrimaryClip(ClipData.newUri(ctx.contentResolver, "이모티콘", uri(ctx, f)))
    }

    /** 사진첩(Pictures/내 이모티콘)에 저장 */
    fun saveToGallery(ctx: Context, name: String, b64: String) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name-${System.currentTimeMillis()}.png")
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/내 이모티콘")
        }
        val r = ctx.contentResolver
        val u = r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("저장 실패")
        r.openOutputStream(u)?.use { it.write(Base64.decode(b64, Base64.DEFAULT)) }
    }
}

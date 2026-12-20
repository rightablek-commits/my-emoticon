package com.myemoticon.app

import android.content.ClipDescription
import android.graphics.BitmapFactory
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/** 내가 만든 이모티콘이 격자로 보이는 키보드. 누르면 입력창(카톡 등)으로 보냄. */
class StickerKeyboard : InputMethodService() {
    private var files: List<File> = emptyList()
    private lateinit var grid: GridView
    private lateinit var empty: TextView
    private val thumbs = HashMap<String, android.graphics.Bitmap>()

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FFD93B"))
        }
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(4), dp(4), dp(4))
        }
        bar.addView(TextView(this).apply {
            text = "내 이모티콘"
            setTextColor(Color.parseColor("#1D1A10"))
            textSize = 16f
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(Button(this).apply {
            text = "ABC 키보드"
            isAllCaps = false
            setOnClickListener { backToKeyboard() }
        })
        root.addView(bar)

        empty = TextView(this).apply {
            text = "아직 이모티콘이 없어요.\n'내 이모티콘' 앱에서 만들면 여기에 나와요."
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#6B5F2C"))
            setPadding(dp(16), dp(40), dp(16), dp(40))
        }
        grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(6)
            horizontalSpacing = dp(6)
            setPadding(dp(8), dp(4), dp(8), dp(8))
            clipToPadding = false
            setBackgroundColor(Color.WHITE)
            adapter = Adapter()
            setOnItemClickListener { _, _, pos, _ -> send(files[pos]) }
        }
        root.addView(empty, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)))
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(260)))
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        files = Stickers.list(this)
        empty.visibility = if (files.isEmpty()) View.VISIBLE else View.GONE
        grid.visibility = if (files.isEmpty()) View.GONE else View.VISIBLE
        (grid.adapter as BaseAdapter).notifyDataSetChanged()
    }

    private fun backToKeyboard() {
        if (Build.VERSION.SDK_INT >= 28 && switchToPreviousInputMethod()) return
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    private fun send(f: File) {
        val info = currentInputEditorInfo
        val ic = currentInputConnection
        val uri = Stickers.uri(this, f)
        val accepts = info != null && EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes("image/png", it) }
        if (accepts && ic != null) {
            val content = InputContentInfoCompat(uri, ClipDescription("이모티콘", arrayOf("image/png")), null)
            val ok = InputConnectionCompat.commitContent(ic, info!!, content, InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)
            if (ok) return
        }
        // 이 앱이 키보드 이미지 입력을 받지 않으면: 복사해 두고 붙여넣기 안내
        Stickers.copy(this, f)
        Toast.makeText(this, "이 앱은 키보드로 바로 보내기를 막아 두어 복사했어요. 입력창을 길게 눌러 붙여넣기 하세요.", Toast.LENGTH_LONG).show()
    }

    private fun thumb(f: File): android.graphics.Bitmap? = thumbs.getOrPut(f.path) {
        val o = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeFile(f.path, o) ?: return null
    }

    inner class Adapter : BaseAdapter() {
        override fun getCount() = files.size
        override fun getItem(p: Int) = files[p]
        override fun getItemId(p: Int) = p.toLong()
        override fun getView(p: Int, convert: View?, parent: ViewGroup?): View {
            val iv = (convert as? ImageView) ?: ImageView(this@StickerKeyboard).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(80))
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(4), dp(4), dp(4), dp(4))
            }
            iv.setImageBitmap(thumb(files[p]))
            iv.contentDescription = "이모티콘 ${p + 1}"
            return iv
        }
    }
}

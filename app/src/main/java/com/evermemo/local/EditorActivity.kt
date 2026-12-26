package com.evermemo.local

import android.app.Activity
import android.app.AlertDialog
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.widget.ImageButton
import android.widget.TextView

class EditorActivity : Activity() {

    private lateinit var db: MemoDbHelper
    private lateinit var editContent: BulletEditText
    private lateinit var btnBullet: ImageButton
    private lateinit var btnDelete: ImageButton
    private lateinit var textUpdatedAt: TextView

    private var memoId: Long = NO_ID
    private var lastSavedContent: String = ""
    private var isDeleted: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }
        setContentView(R.layout.activity_editor)

        db = MemoDbHelper.getInstance(this)
        editContent = findViewById(R.id.edit_content)
        btnBullet = findViewById(R.id.btn_bullet)
        btnDelete = findViewById(R.id.btn_delete)
        textUpdatedAt = findViewById(R.id.text_updated_at)

        val root: View = findViewById(R.id.root_editor)
        val topBar: View = findViewById(R.id.editor_top_bar)
        val btnBack: ImageButton = findViewById(R.id.btn_back)

        applyInsets(root, topBar)

        editContent.onBulletStateChanged = { isBulleted ->
            updateBulletIconTint(isBulleted)
        }

        memoId = intent.getLongExtra(EXTRA_MEMO_ID, NO_ID)
        if (memoId != NO_ID) {
            val memo = db.getMemoById(memoId)
            if (memo != null) {
                lastSavedContent = memo.content
                editContent.setContentPlain(memo.content)
                textUpdatedAt.text = MemoTimeFormatter.format(memo.updatedAt)
                textUpdatedAt.visibility = View.VISIBLE
                btnDelete.visibility = View.VISIBLE
            } else {
                memoId = NO_ID
                btnDelete.visibility = View.GONE
            }
        } else {
            btnDelete.visibility = View.GONE
            editContent.requestFocus()
            editContent.post {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(editContent, InputMethodManager.SHOW_IMPLICIT)
            }
        }

        updateBulletIconTint(editContent.isCurrentLineBulleted())

        btnBack.setOnClickListener {
            finish()
        }

        btnBullet.setOnClickListener {
            editContent.requestFocus()
            editContent.toggleBullet()
        }

        btnDelete.setOnClickListener {
            confirmDelete()
        }
    }

    override fun onPause() {
        super.onPause()
        saveIfNeeded()
    }

    private fun saveIfNeeded() {
        if (isDeleted) return
        val content = editContent.text?.toString() ?: ""

        if (BulletEditText.isEffectivelyEmpty(content)) {
            if (memoId != NO_ID) {
                db.deleteMemo(memoId)
                memoId = NO_ID
                lastSavedContent = ""
            }
            return
        }

        if (content == lastSavedContent) return

        val now = System.currentTimeMillis()
        if (memoId == NO_ID) {
            memoId = db.insertMemo(content, now)
        } else {
            db.updateMemo(memoId, content, now)
        }
        lastSavedContent = content
        textUpdatedAt.text = MemoTimeFormatter.format(now)
        textUpdatedAt.visibility = View.VISIBLE
        btnDelete.visibility = View.VISIBLE
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_title)
            .setMessage(R.string.delete_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                isDeleted = true
                if (memoId != NO_ID) {
                    db.deleteMemo(memoId)
                }
                finish()
            }
            .show()
    }

    private fun updateBulletIconTint(active: Boolean) {
        val color = getColor(if (active) R.color.accent_green else R.color.icon_default)
        btnBullet.imageTintList = ColorStateList.valueOf(color)
    }

    private fun applyInsets(root: View, topBar: View) {
        root.setOnApplyWindowInsetsListener { _, insets ->
            val top: Int
            val bottom: Int
            val left: Int
            val right: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                top = bars.top
                bottom = bars.bottom
                left = bars.left
                right = bars.right
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
                @Suppress("DEPRECATION")
                left = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                right = insets.systemWindowInsetRight
            }

            topBar.setPadding(left, top, right, 0)
            root.setPadding(0, 0, 0, bottom)
            insets
        }
    }

    companion object {
        const val EXTRA_MEMO_ID = "memo_id"
        const val NO_ID = -1L
    }
}

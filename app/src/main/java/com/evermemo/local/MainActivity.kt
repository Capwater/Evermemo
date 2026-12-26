package com.evermemo.local

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.StaggeredGridLayoutManager

class MainActivity : Activity() {

    private lateinit var db: MemoDbHelper
    private lateinit var adapter: MemoAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }
        setContentView(R.layout.activity_main)

        db = MemoDbHelper.getInstance(this)
        recyclerView = findViewById(R.id.recycler_memos)
        emptyView = findViewById(R.id.text_empty)
        val topBar: View = findViewById(R.id.top_bar)
        val btnNew: ImageButton = findViewById(R.id.btn_new)

        applyInsets(topBar, btnNew)

        adapter = MemoAdapter(
            onClick = { memo ->
                openEditor(memo.id)
            },
            onLongClick = { memo ->
                confirmDelete(memo)
            }
        )

        recyclerView.layoutManager = StaggeredGridLayoutManager(
            2,
            StaggeredGridLayoutManager.VERTICAL
        ).apply {
            gapStrategy = StaggeredGridLayoutManager.GAP_HANDLING_MOVE_ITEMS_BETWEEN_SPANS
        }
        recyclerView.adapter = adapter

        btnNew.setOnClickListener {
            openEditor(EditorActivity.NO_ID)
        }
    }

    override fun onResume() {
        super.onResume()
        loadMemos()
    }

    private fun loadMemos() {
        val memos = db.getAllMemos()
        adapter.submitList(memos)
        val isEmpty = memos.isEmpty()
        emptyView.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun openEditor(memoId: Long) {
        val intent = Intent(this, EditorActivity::class.java).apply {
            if (memoId != EditorActivity.NO_ID) {
                putExtra(EditorActivity.EXTRA_MEMO_ID, memoId)
            }
        }
        startActivity(intent)
    }

    private fun confirmDelete(memo: Memo) {
        AlertDialog.Builder(this)
            .setTitle(R.string.delete_title)
            .setMessage(R.string.delete_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                db.deleteMemo(memo.id)
                loadMemos()
            }
            .show()
    }

    private fun applyInsets(topBar: View, btnNew: View) {
        val root: View = findViewById(R.id.root_main)
        val baseFabBottom = (btnNew.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin
        val baseFabEnd = (btnNew.layoutParams as ViewGroup.MarginLayoutParams).rightMargin
        val baseListBottom = recyclerView.paddingBottom

        root.setOnApplyWindowInsetsListener { _, insets ->
            val top: Int
            val bottom: Int
            val left: Int
            val right: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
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
            recyclerView.setPadding(
                recyclerView.paddingLeft,
                recyclerView.paddingTop,
                recyclerView.paddingRight,
                baseListBottom + bottom
            )
            (btnNew.layoutParams as ViewGroup.MarginLayoutParams).apply {
                bottomMargin = baseFabBottom + bottom
                rightMargin = baseFabEnd + right
            }
            btnNew.requestLayout()
            insets
        }
    }
}

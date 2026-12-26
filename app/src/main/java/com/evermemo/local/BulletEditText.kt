package com.evermemo.local

import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.util.AttributeSet
import android.widget.EditText
import kotlin.math.max
import kotlin.math.min

/**
 * Plain-text EditText with opt-in EverMemo-style "• " bullet list support.
 *
 * Bullets never appear unless the user taps the top-right bullet toggle button
 * (or presses Enter on a line that already begins with "• ").
 */
class BulletEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : EditText(context, attrs, defStyleAttr) {

    var onBulletStateChanged: ((isBulleted: Boolean) -> Unit)? = null

    private var isApplyingBulletEdit = false
    private var pendingNewlinePos = -1

    init {
        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (isApplyingBulletEdit) return
                pendingNewlinePos = if (
                    hasFocus() &&
                    count == 1 &&
                    s != null &&
                    start >= 0 &&
                    start < s.length &&
                    s[start] == '\n'
                ) {
                    start
                } else {
                    -1
                }
            }

            override fun afterTextChanged(editable: Editable?) {
                if (isApplyingBulletEdit || editable == null) return
                val nlPos = pendingNewlinePos
                pendingNewlinePos = -1
                if (nlPos > 0 && nlPos < editable.length && editable[nlPos] == '\n') {
                    handleNewlineAfter(editable, nlPos)
                }
                notifyBulletState()
            }
        })
    }

    fun setContentPlain(content: String) {
        isApplyingBulletEdit = true
        try {
            setText(content)
        } finally {
            isApplyingBulletEdit = false
        }
        notifyBulletState()
    }

    fun isCurrentLineBulleted(): Boolean {
        val cs = text ?: return false
        val pos = selectionStart.coerceIn(0, cs.length)
        val lineStart = findLineStart(cs, pos)
        val lineEnd = findLineEnd(cs, pos)
        return cs.subSequence(lineStart, lineEnd).startsWith(BULLET_PREFIX)
    }

    fun toggleBullet() {
        val editable = text ?: return
        val rawStart = selectionStart.coerceIn(0, editable.length)
        val rawEnd = selectionEnd.coerceIn(0, editable.length)
        val selStart = min(rawStart, rawEnd)
        val selEnd = max(rawStart, rawEnd)

        isApplyingBulletEdit = true
        try {
            if (selStart == selEnd) {
                val lineStart = findLineStart(editable, selStart)
                val lineEnd = findLineEnd(editable, selStart)
                val isBulleted = editable.subSequence(lineStart, lineEnd).startsWith(BULLET_PREFIX)
                val newCursor: Int
                if (isBulleted) {
                    editable.delete(lineStart, lineStart + BULLET_PREFIX.length)
                    newCursor = (selStart - BULLET_PREFIX.length).coerceAtLeast(lineStart)
                } else {
                    editable.insert(lineStart, BULLET_PREFIX)
                    newCursor = selStart + BULLET_PREFIX.length
                }
                setSelection(newCursor.coerceIn(0, editable.length))
            } else {
                val effectiveEnd = if (selEnd > selStart && editable[selEnd - 1] == '\n') {
                    selEnd - 1
                } else {
                    selEnd
                }
                val lines = collectLines(editable, selStart, effectiveEnd)
                val nonEmpty = lines.filter { it.first < it.second }
                val targets = if (nonEmpty.isNotEmpty()) nonEmpty else lines
                val shouldRemove = targets.all {
                    editable.subSequence(it.first, it.second).startsWith(BULLET_PREFIX)
                }

                var newSelStart = selStart
                var newSelEnd = selEnd
                val prefixLen = BULLET_PREFIX.length

                for ((lineStart, lineEnd) in targets.asReversed()) {
                    val hasBullet = editable.subSequence(lineStart, lineEnd).startsWith(BULLET_PREFIX)
                    if (shouldRemove && hasBullet) {
                        editable.delete(lineStart, lineStart + prefixLen)
                        if (lineStart < newSelStart) {
                            newSelStart -= min(newSelStart, lineStart + prefixLen) - lineStart
                        }
                        if (lineStart < newSelEnd) {
                            newSelEnd -= min(newSelEnd, lineStart + prefixLen) - lineStart
                        }
                    } else if (!shouldRemove && !hasBullet) {
                        editable.insert(lineStart, BULLET_PREFIX)
                        if (lineStart <= newSelStart) {
                            newSelStart += prefixLen
                        }
                        if (lineStart <= newSelEnd) {
                            newSelEnd += prefixLen
                        }
                    }
                }
                val safeStart = newSelStart.coerceIn(0, editable.length)
                val safeEnd = newSelEnd.coerceIn(safeStart, editable.length)
                setSelection(safeStart, safeEnd)
            }
        } finally {
            isApplyingBulletEdit = false
        }
        notifyBulletState()
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (!isApplyingBulletEdit) {
            notifyBulletState()
        }
    }

    private fun handleNewlineAfter(editable: Editable, nlPos: Int) {
        val prevLineStart = findLineStart(editable, nlPos)
        val prevLine = editable.subSequence(prevLineStart, nlPos).toString()
        if (prevLine == BULLET_PREFIX) {
            // Pressing Enter on an empty bullet line removes the bullet and exits list mode.
            isApplyingBulletEdit = true
            try {
                editable.delete(prevLineStart, nlPos + 1)
                setSelection(prevLineStart.coerceIn(0, editable.length))
            } finally {
                isApplyingBulletEdit = false
            }
        } else if (prevLine.startsWith(BULLET_PREFIX)) {
            // Pressing Enter on a populated bullet line continues the list.
            isApplyingBulletEdit = true
            try {
                editable.insert(nlPos + 1, BULLET_PREFIX)
                setSelection((nlPos + 1 + BULLET_PREFIX.length).coerceIn(0, editable.length))
            } finally {
                isApplyingBulletEdit = false
            }
        }
    }

    private fun notifyBulletState() {
        onBulletStateChanged?.invoke(isCurrentLineBulleted())
    }

    private fun collectLines(cs: CharSequence, startPos: Int, endPos: Int): List<Pair<Int, Int>> {
        val result = ArrayList<Pair<Int, Int>>()
        var lineStart = findLineStart(cs, startPos)
        val lastLineEnd = findLineEnd(cs, endPos)
        while (lineStart <= lastLineEnd) {
            val lineEnd = findLineEnd(cs, lineStart)
            result.add(lineStart to lineEnd)
            if (lineEnd >= cs.length) break
            lineStart = lineEnd + 1
        }
        return result
    }

    private fun findLineStart(cs: CharSequence, pos: Int): Int {
        if (pos <= 0) return 0
        var i = (pos - 1).coerceAtMost(cs.length - 1)
        while (i >= 0) {
            if (cs[i] == '\n') return i + 1
            i--
        }
        return 0
    }

    private fun findLineEnd(cs: CharSequence, pos: Int): Int {
        var i = pos.coerceAtLeast(0)
        while (i < cs.length) {
            if (cs[i] == '\n') return i
            i++
        }
        return cs.length
    }

    companion object {
        const val BULLET_PREFIX = "• "

        fun isEffectivelyEmpty(content: String): Boolean {
            if (content.isBlank()) return true
            return content.lineSequence().all { line ->
                val t = line.trim()
                t.isEmpty() || t == "•"
            }
        }
    }
}

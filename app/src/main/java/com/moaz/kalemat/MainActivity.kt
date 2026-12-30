package com.moaz.kalemat

import android.animation.ObjectAnimator
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private val C_BG = 0xFF0B0B0F.toInt()
    private val C_CARD = 0xFF15151C.toInt()
    private val C_STROKE = 0xFF2A2A36.toInt()
    private val C_GOLD = 0xFFE8B65A.toInt()
    private val C_TEXT = 0xFFF2EFE9.toInt()
    private val C_MUTED = 0xFF8A8A97.toInt()
    private val C_RED = 0xFFE0655A.toInt()
    private val C_GREEN = 0xFF5FC98A.toInt()

    private lateinit var tvLevel: TextView
    private lateinit var tvScore: TextView
    private lateinit var tvBest: TextView
    private lateinit var tvHint: TextView
    private lateinit var slotsRow: LinearLayout
    private lateinit var tilesBox: LinearLayout
    private lateinit var tvFeedback: TextView
    private lateinit var btnHint: TextView
    private lateinit var btnRestart: TextView
    private lateinit var btnSkip: TextView

    private var levelIndex = 0
    private var score = 0
    private var best = 0

    private var word = ""
    private val tileLetters = ArrayList<Char>()
    private val tileUsed = ArrayList<Boolean>()
    private val tileViews = ArrayList<TextView>()
    private val slotLetters = ArrayList<Char?>()
    private val slotLocked = ArrayList<Boolean>()
    private val slotViews = ArrayList<TextView>()

    private var attempts = 0
    private var busy = false

    private val prefs by lazy { getSharedPreferences("kalemat", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        loadPrefs()
        buildUi()
        startLevel(levelIndex)
    }

    override fun onPause() {
        super.onPause()
        savePrefs()
    }

    private fun loadPrefs() {
        score = prefs.getInt("score", 0)
        best = prefs.getInt("best", 0)
        levelIndex = prefs.getInt("level", 0)
    }

    private fun savePrefs() {
        prefs.edit().putInt("score", score).putInt("best", best).putInt("level", levelIndex).apply()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun bold() = ResourcesCompat.getFont(this, R.font.tajawal_extrabold)
    private fun semi() = ResourcesCompat.getFont(this, R.font.tajawal_bold)
    private fun regular() = ResourcesCompat.getFont(this, R.font.tajawal_medium)

    private fun card(bg: Int, stroke: Int, radius: Int): android.graphics.drawable.GradientDrawable {
        val d = android.graphics.drawable.GradientDrawable()
        d.setColor(bg)
        d.cornerRadius = dp(radius).toFloat()
        d.setStroke(dp(1), stroke)
        return d
    }

    private fun label(text: String, size: Int, color: Int, font: android.graphics.Typeface?): TextView {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color)
        t.textSize = size.toFloat()
        t.typeface = font
        t.includeFontPadding = false
        return t
    }

    private fun buildUi() {
        val root = FrameLayout(this)
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.setBackgroundColor(C_BG)

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.setPadding(dp(20), dp(24), dp(20), dp(20))
        root.addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        ViewCompat.setOnApplyWindowInsetsListener(column) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val l = dp(20) + bars.left
            val t = dp(24) + bars.top
            val r = dp(20) + bars.right
            val b = dp(20) + bars.bottom
            if (v.paddingLeft != l || v.paddingTop != t || v.paddingRight != r || v.paddingBottom != b) {
                v.setPadding(l, t, r, b)
            }
            insets
        }

        val topRow = LinearLayout(this)
        topRow.orientation = LinearLayout.HORIZONTAL
        topRow.gravity = Gravity.CENTER_VERTICAL
        column.addView(topRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        tvLevel = label("المستوى 1", 15, C_GOLD, semi())
        tvLevel.contentDescription = "المستوى الحالي"
        tvLevel.background = card(C_CARD, C_STROKE, 14)
        tvLevel.setPadding(dp(14), dp(7), dp(14), dp(7))
        topRow.addView(tvLevel, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val spacer = View(this)
        topRow.addView(spacer, LinearLayout.LayoutParams(0, dp(1), 1f))

        tvBest = label("أحسن 0", 13, C_MUTED, regular())
        tvBest.contentDescription = "أحسن نتيجة"
        topRow.addView(tvBest, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        tvScore = label("0 نقطة", 16, C_TEXT, bold())
        tvScore.gravity = Gravity.CENTER
        val scoreParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        scoreParams.topMargin = dp(14)
        column.addView(tvScore, scoreParams)
        tvScore.contentDescription = "النقاط"

        val spacerA = View(this)
        column.addView(spacerA, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        tvHint = label("", 15, C_TEXT, regular())
        tvHint.gravity = Gravity.CENTER
        tvHint.background = card(C_CARD, C_STROKE, 18)
        tvHint.setPadding(dp(16), dp(14), dp(16), dp(14))
        column.addView(tvHint, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        tvHint.contentDescription = "تلميح الكلمة"

        slotsRow = LinearLayout(this)
        slotsRow.orientation = LinearLayout.HORIZONTAL
        slotsRow.gravity = Gravity.CENTER
        val slotsParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slotsParams.topMargin = dp(18)
        column.addView(slotsRow, slotsParams)

        tilesBox = LinearLayout(this)
        tilesBox.orientation = LinearLayout.VERTICAL
        val tilesParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        tilesParams.topMargin = dp(22)
        column.addView(tilesBox, tilesParams)

        val spacerB = View(this)
        column.addView(spacerB, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val buttons = LinearLayout(this)
        buttons.orientation = LinearLayout.HORIZONTAL
        buttons.gravity = Gravity.CENTER
        val buttonsParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        buttonsParams.topMargin = dp(18)
        column.addView(buttons, buttonsParams)

        btnHint = label("تلميح  \u2066-15\u2069", 14, C_BG, bold())
        btnHint.gravity = Gravity.CENTER
        btnHint.background = card(C_GOLD, C_GOLD, 16)
        btnHint.setPadding(0, dp(13), 0, dp(13))
        btnHint.contentDescription = "زر التلميح"
        buttons.addView(btnHint, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        btnRestart = label("إعادة", 14, C_TEXT, semi())
        btnRestart.gravity = Gravity.CENTER
        btnRestart.background = card(C_CARD, C_STROKE, 16)
        btnRestart.setPadding(0, dp(13), 0, dp(13))
        btnRestart.contentDescription = "زر الإعادة"
        val restartParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        restartParams.marginStart = dp(10)
        buttons.addView(btnRestart, restartParams)

        btnSkip = label("تخطي", 14, C_MUTED, semi())
        btnSkip.gravity = Gravity.CENTER
        btnSkip.background = card(C_CARD, C_STROKE, 16)
        btnSkip.setPadding(0, dp(13), 0, dp(13))
        btnSkip.contentDescription = "زر التخطي"
        btnSkip.visibility = View.GONE
        val skipParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        skipParams.marginStart = dp(10)
        buttons.addView(btnSkip, skipParams)

        tvFeedback = label("", 40, C_GREEN, bold())
        tvFeedback.gravity = Gravity.CENTER
        tvFeedback.setPadding(dp(30), dp(10), dp(30), dp(10))
        tvFeedback.visibility = View.INVISIBLE
        tvFeedback.contentDescription = "النتيجة"
        root.addView(tvFeedback, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        setContentView(root)

        btnHint.setOnClickListener { useHint() }
        btnRestart.setOnClickListener { clearSlots(); attempts = 0; btnSkip.visibility = View.GONE }
        btnSkip.setOnClickListener { nextLevel(false) }
    }

    private fun startLevel(index: Int) {
        val level = Words.LEVELS[index % Words.LEVELS.size]
        word = level.word
        attempts = 0
        busy = false
        btnSkip.visibility = View.GONE
        tvFeedback.visibility = View.INVISIBLE
        tvLevel.text = "المستوى ${index + 1}"
        tvHint.text = level.hint
        tvScore.text = "$score نقطة"
        tvBest.text = "أحسن $best"

        tileLetters.clear()
        tileUsed.clear()
        tileViews.clear()
        slotLetters.clear()
        slotLocked.clear()
        slotViews.clear()

        for (c in word) tileLetters.add(c)

        slotsRow.removeAllViews()
        for (i in 0 until word.length) {
            slotLetters.add(null)
            slotLocked.add(false)
            val slot = label("", if (word.length >= 6) 22 else 26, C_TEXT, bold())
            slot.gravity = Gravity.CENTER
            slot.background = card(C_CARD, C_STROKE, 14)
            slot.contentDescription = "خانة:$i"
            val lp = LinearLayout.LayoutParams(0, dp(58), 1f)
            lp.marginStart = dp(4)
            lp.marginEnd = dp(4)
            slotsRow.addView(slot, lp)
            slotViews.add(slot)
            slot.setOnClickListener { onSlotTap(i) }
        }

        for (tileIndex in 0 until word.length) {
            val letter = tileLetters[tileIndex]
            val tile = label(letter.toString(), 32, C_TEXT, bold())
            tile.gravity = Gravity.CENTER
            tile.background = card(C_CARD, C_STROKE, 18)
            tile.contentDescription = "حرف:$letter:$tileIndex"
            tile.setOnClickListener { onTileTap(tileIndex) }
            tileViews.add(tile)
            tileUsed.add(false)
        }

        tilesBox.removeAllViews()
        val order = shuffledOrder()
        val perRow = 4
        val rowCount = (order.size + perRow - 1) / perRow
        for (r in 0 until rowCount) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER
            val rowParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            rowParams.topMargin = dp(10)
            tilesBox.addView(row, rowParams)
            val slice = order.subList(r * perRow, minOf((r + 1) * perRow, order.size))
            for (tileIndex in slice) {
                val lp = LinearLayout.LayoutParams(0, dp(72), 1f)
                lp.marginStart = dp(5)
                lp.marginEnd = dp(5)
                row.addView(tileViews[tileIndex], lp)
            }
            if (rowCount > 1) {
                repeat(perRow - slice.size) {
                    val filler = View(this)
                    val lp = LinearLayout.LayoutParams(0, dp(72), 1f)
                    lp.marginStart = dp(5)
                    lp.marginEnd = dp(5)
                    row.addView(filler, lp)
                }
            }
        }
    }

    private fun shuffledOrder(): List<Int> {
        val base = (0 until word.length).toMutableList()
        var order = base.shuffled(Random(System.nanoTime()))
        var guard = 0
        while (order.joinToString("") { tileLetters[it].toString() } == word && guard < 40) {
            order = base.shuffled(Random(System.nanoTime() + guard))
            guard++
        }
        return order
    }

    private fun onTileTap(tileIndex: Int) {
        if (busy) return
        if (tileUsed[tileIndex]) return
        val slot = firstEmptySlot()
        if (slot < 0) return
        tileUsed[tileIndex] = true
        slotLetters[slot] = tileLetters[tileIndex]
        renderSlot(slot)
        renderTile(tileIndex)
        tileViews[tileIndex].performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        tileViews[tileIndex].animate().scaleX(0.9f).scaleY(0.9f).setDuration(70).withEndAction {
            tileViews[tileIndex].animate().scaleX(1f).scaleY(1f).setDuration(90).start()
        }.start()
        if (allFilled()) checkWord()
    }

    private fun onSlotTap(slot: Int) {
        if (busy) return
        if (slotLocked[slot]) return
        val letter = slotLetters[slot] ?: return
        slotLetters[slot] = null
        renderSlot(slot)
        val idx = tileViews.indices.firstOrNull { tileLetters[it] == letter && tileUsed[it] }
        if (idx != null) {
            tileUsed[idx] = false
            renderTile(idx)
        }
    }

    private fun firstEmptySlot(): Int = slotLetters.indexOfFirst { it == null }

    private fun allFilled(): Boolean = slotLetters.none { it == null }

    private fun renderSlot(slot: Int) {
        val v = slotViews[slot]
        val letter = slotLetters[slot]
        v.text = letter?.toString() ?: ""
        v.background = if (letter != null) card(0xFF1E1B14.toInt(), C_GOLD, 14) else card(C_CARD, C_STROKE, 14)
        if (letter != null) {
            v.scaleX = 0.8f
            v.scaleY = 0.8f
            v.animate().scaleX(1f).scaleY(1f).setDuration(140).setInterpolator(OvershootInterpolator()).start()
        }
    }

    private fun renderTile(index: Int) {
        val v = tileViews[index]
        if (tileUsed[index]) {
            v.alpha = 0.25f
            v.setTextColor(C_MUTED)
        } else {
            v.alpha = 1f
            v.setTextColor(C_TEXT)
        }
    }

    private fun clearSlots() {
        for (i in slotLetters.indices) {
            if (!slotLocked[i]) slotLetters[i] = null
        }
        for (i in tileViews.indices) tileUsed[i] = false
        for (i in slotLetters.indices) {
            if (slotLetters[i] != null) {
                val idx = tileViews.indices.firstOrNull { tileLetters[it] == slotLetters[i] && !tileUsed[it] }
                if (idx != null) tileUsed[idx] = true
            }
            renderSlot(i)
        }
        for (i in tileViews.indices) renderTile(i)
    }

    private fun useHint() {
        if (busy) return
        val target = slotLetters.indices.firstOrNull { slotLetters[it] != word[it] }
        if (target == null) return
        if (slotLetters[target] != null) {
            val old = slotLetters[target]
            val idx = tileViews.indices.firstOrNull { tileLetters[it] == old && tileUsed[it] }
            if (idx != null) {
                tileUsed[idx] = false
                renderTile(idx)
            }
        }
        val needed = word[target]
        val tileIdx = tileViews.indices.firstOrNull { tileLetters[it] == needed && !tileUsed[it] }
        if (tileIdx != null) {
            tileUsed[tileIdx] = true
            renderTile(tileIdx)
        }
        slotLetters[target] = needed
        slotLocked[target] = true
        renderSlot(target)
        slotViews[target].background = card(0xFF241F12.toInt(), C_GOLD, 14)
        score = maxOf(0, score - 15)
        tvScore.text = "$score نقطة"
        if (score > best) {
            best = score
            tvBest.text = "أحسن $best"
        }
        savePrefs()
        btnHint.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        if (allFilled()) checkWord()
    }

    private fun checkWord() {
        val typed = slotLetters.joinToString("") { it.toString() }
        if (typed == word) onCorrect() else onWrong()
    }

    private fun onCorrect() {
        busy = true
        var points = word.length * 10
        if (attempts == 0) points += 10
        score += points
        if (score > best) best = score
        tvScore.text = "$score نقطة"
        tvBest.text = "أحسن $best"
        savePrefs()
        showFeedback("صح", C_GREEN)
        slotsRow.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        )
        slotsRow.postDelayed({
            hideFeedback()
            nextLevel(true)
        }, 950)
    }

    private fun onWrong() {
        busy = true
        attempts++
        showFeedback("غلط", C_RED)
        slotsRow.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
        )
        ObjectAnimator.ofFloat(slotsRow, "translationX", 0f, -18f, 18f, -12f, 12f, 0f)
            .setDuration(380).start()
        if (attempts >= 3) btnSkip.visibility = View.VISIBLE
        slotsRow.postDelayed({
            hideFeedback()
            clearSlots()
            busy = false
        }, 720)
    }

    private fun nextLevel(scored: Boolean) {
        levelIndex += 1
        savePrefs()
        startLevel(levelIndex)
        if (scored) {
            tvScore.animate().alpha(0.4f).setDuration(120).withEndAction {
                tvScore.animate().alpha(1f).setDuration(220).start()
            }.start()
        }
    }

    private fun showFeedback(text: String, color: Int) {
        tvFeedback.text = text
        tvFeedback.setTextColor(color)
        tvFeedback.background = card(C_CARD, color, 24)
        tvFeedback.visibility = View.VISIBLE
        tvFeedback.post {
            val parent = tvFeedback.parent as? View
            if (parent != null) {
                val restingTop = (parent.height - tvFeedback.height) / 2f
                val wantedTop = (slotsRow.top - dp(20) - tvFeedback.height).toFloat()
                tvFeedback.translationY = wantedTop - restingTop
            }
        }
        tvFeedback.alpha = 0f
        tvFeedback.scaleX = 0.3f
        tvFeedback.scaleY = 0.3f
        tvFeedback.animate().alpha(1f).scaleX(1.18f).scaleY(1.18f)
            .setDuration(240).setInterpolator(OvershootInterpolator()).withEndAction {
                tvFeedback.animate().scaleX(1f).scaleY(1f).setDuration(130).start()
            }.start()
    }

    private fun hideFeedback() {
        tvFeedback.animate().alpha(0f).setDuration(180).withEndAction {
            tvFeedback.visibility = View.INVISIBLE
            tvFeedback.translationY = 0f
        }.start()
    }
}

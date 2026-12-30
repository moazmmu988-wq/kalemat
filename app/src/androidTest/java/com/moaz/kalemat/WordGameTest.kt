package com.moaz.kalemat

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class WordGameTest {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun shot(name: String) {
        val inst = InstrumentationRegistry.getInstrumentation()
        val bmp = inst.uiAutomation.takeScreenshot()
        val dir = File(inst.targetContext.getExternalFilesDir(null), "shots")
        dir.mkdirs()
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun levelNumber(): Int {
        var chip = device.wait(Until.findObject(By.desc("المستوى الحالي")), 15000)
        if (chip == null) {
            device.wakeUp()
            Thread.sleep(1500)
            chip = device.wait(Until.findObject(By.desc("المستوى الحالي")), 15000)
        }
        assertNotNull("level chip not found", chip)
        return (chip.text ?: "").replace(Regex("[^0-9]"), "").toInt()
    }

    private fun scoreValue(): Int {
        val s = device.wait(Until.findObject(By.desc("النقاط")), 5000)
        assertNotNull("score view not found", s)
        return (s.text ?: "").replace(Regex("[^0-9]"), "").toInt()
    }

    private fun feedbackText(timeoutMs: Long = 2500): String? {
        val obj = device.wait(Until.findObject(By.desc("النتيجة")), timeoutMs)
        return obj?.text
    }

    private fun assertTilesMatch(word: String) {
        val letters = device.findObjects(By.descStartsWith("حرف:"))
            .mapNotNull { it.contentDescription?.split(":")?.getOrNull(1) }
        println("BOARD word=$word tiles=${letters.joinToString("")} count=${letters.size}")
        assertEquals("the board must show one tile per letter", word.length, letters.size)
        assertEquals(
            "the tiles must be exactly the letters of the answer",
            word.map { it.toString() }.sorted(),
            letters.sorted()
        )
    }

    private fun tapTiles(word: String) {
        val used = HashSet<Int>()
        for (ch in word) {
            val tiles = device.findObjects(By.descStartsWith("حرف:$ch:"))
            assertTrue("no tile left for letter $ch", tiles.isNotEmpty())
            val tile = tiles.firstOrNull { o ->
                val idx = o.contentDescription.split(":")[2].toIntOrNull() ?: -1
                idx >= 0 && idx !in used
            }
            assertNotNull("tile for letter $ch already used", tile)
            used.add(tile!!.contentDescription.split(":")[2].toInt())
            tile.click()
            Thread.sleep(160)
        }
    }

    @Test
    fun fullGameRun() {
        ActivityScenario.launch(MainActivity::class.java)
        device.wait(Until.hasObject(By.desc("المستوى الحالي")), 20000)

        // ---- play three levels with real taps ----
        for (step in 0 until 3) {
            val lvl = levelNumber()
            val word = Words.LEVELS[(lvl - 1) % Words.LEVELS.size].word
            assertTilesMatch(word)
            shot("0${step + 1}-level-$lvl-start.png")
            tapTiles(word)
            val fb = feedbackText()
            assertEquals("level $lvl should be accepted", "صح", fb)
            shot("0${step + 1}b-level-$lvl-correct.png")
            device.wait(Until.findObject(By.desc("المستوى الحالي")), 4000)
            Thread.sleep(1600)
        }

        // ---- a wrong order must be rejected ----
        val lvl = levelNumber()
        val word = Words.LEVELS[(lvl - 1) % Words.LEVELS.size].word
        assertTilesMatch(word)
        var wrong = word.reversed()
        if (wrong == word) wrong = word.substring(1) + word[0]
        tapTiles(wrong)
        assertEquals("wrong order should be rejected", "غلط", feedbackText())
        shot("04-wrong-order.png")
        Thread.sleep(1200)

        // ---- hint reveals a letter and costs points ----
        val before = scoreValue()
        device.findObject(By.desc("زر التلميح"))!!.click()
        Thread.sleep(700)
        val after = scoreValue()
        assertEquals("hint should cost 15 points", maxOf(0, before - 15), after)
        val filled = device.findObjects(By.descStartsWith("خانة:")).count { !it.text.isNullOrEmpty() }
        assertTrue("hint should fill one slot", filled >= 1)
        shot("05-hint-used.png")

        // ---- three wrong tries reveal skip, skip moves to the next level ----
        repeat(2) {
            tapTiles(wrong)
            Thread.sleep(1400)
        }
        val skip = device.wait(Until.findObject(By.desc("زر التخطي")), 4000)
        assertNotNull("skip button should appear after three wrong tries", skip)
        shot("06-skip-visible.png")
        val lvlBeforeSkip = levelNumber()
        skip!!.click()
        Thread.sleep(1200)
        val lvlAfterSkip = levelNumber()
        assertEquals("skip should move to the next level", lvlBeforeSkip + 1, lvlAfterSkip)

        // hand the best score to the persistence test
        val bestText = device.findObject(By.desc("أحسن نتيجة")).text ?: "0"
        val best = bestText.replace(Regex("[^0-9]"), "").toInt()
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "shots")
        dir.mkdirs()
        File(dir, "expected.txt").writeText("$best")
        assertTrue("best score should be positive", best > 0)
    }
}

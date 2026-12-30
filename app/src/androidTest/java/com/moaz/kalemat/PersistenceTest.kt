package com.moaz.kalemat

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * Runs after the app process was force-stopped: the score and best score
 * must still be there.
 */
@RunWith(AndroidJUnit4::class)
class PersistenceTest {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun shot(name: String) {
        val inst = InstrumentationRegistry.getInstrumentation()
        val bmp = inst.uiAutomation.takeScreenshot()
        val dir = File(inst.targetContext.getExternalFilesDir(null), "shots")
        dir.mkdirs()
        FileOutputStream(File(dir, name)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun scoreSurvivesRestart() {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "shots")
        val expected = File(dir, "expected.txt").readText().trim().toInt()

        ActivityScenario.launch(MainActivity::class.java)
        device.wait(Until.hasObject(By.desc("أحسن نتيجة")), 8000)
        Thread.sleep(500)

        val best = device.findObject(By.desc("أحسن نتيجة")).text.replace(Regex("[^0-9]"), "").toInt()
        assertEquals("best score must survive a cold start", expected, best)

        val level = device.findObject(By.desc("المستوى الحالي")).text.replace(Regex("[^0-9]"), "").toInt()
        assertEquals("level must survive a cold start", 5, level)

        shot("07-after-restart.png")
        assertNotNull(device.findObject(By.desc("زر التلميح")))
    }
}

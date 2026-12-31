package com.example.standoffmod

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Environment
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private val PREF = "standoff_prefs"
    private val KEY = "low_res"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.btnToggle).setOnClickListener { toggle() }
        findViewById<Button>(R.id.btnOpen).setOnClickListener { launchGame() }
    }

    private fun texturesDir(): File = File(
        Environment.getExternalStorageDirectory(),
        "Android/data/com.garena.standoff2/files/textures"
    )

    private fun prefs() = getSharedPreferences(PREF, Context.MODE_PRIVATE)

    private fun toggle() {
        val dir = texturesDir()
        if (!dir.exists()) {
            toast("Папка не найдена: ${dir.absolutePath}")
            return
        }
        if (prefs().getBoolean(KEY, false)) {
            restoreOriginals(dir)
            prefs().edit().putBoolean(KEY, false).apply()
            askRestart("Оригиналы восстановлены")
        } else {
            val n = downscaleAll(dir)
            prefs().edit().putBoolean(KEY, true).apply()
            askRestart("Разрешение понижено у $n файлов")
        }
    }

    private fun downscaleAll(dir: File): Int {
        val backup = File(dir, "backup").apply { mkdirs() }
        var count = 0

        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return
            val name = file.name.lowercase()
            val ok = name.endsWith(".png") || name.endsWith(".jpg") ||
                     name.endsWith(".jpeg") || name.endsWith(".webp")
            if (!ok) return

            val copy = File(backup, file.name)
            if (!copy.exists()) file.copyTo(copy, overwrite = true)

            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp == null) return
                val w = maxOf(8, bmp.width / 4)
                val h = maxOf(8, bmp.height / 4)
                val small = Bitmap.createScaledBitmap(bmp, w, h, true)
                FileOutputStream(file).use { out ->
                    small.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                count++
            } catch (e: Exception) {
                // файл пропускаем
            }
        }
        return count
    }

    private fun restoreOriginals(dir: File) {
        val backup = File(dir, "backup")
        if (!backup.exists()) return
        backup.listFiles()?.forEach { f ->
            if (f.isFile) f.copyTo(File(dir, f.name), overwrite = true)
        }
    }

    private fun askRestart(msg: String) {
        AlertDialog.Builder(this)
            .setTitle(msg)
            .setMessage("Открыть Standoff 2?")
            .setPositiveButton("Открыть") { _, _ -> launchGame() }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun launchGame() {
        val intent = packageManager.getLaunchIntentForPackage("com.garena.standoff2")
        if (intent != null) startActivity(intent)
        else toast("Standoff 2 не найден")
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()
}

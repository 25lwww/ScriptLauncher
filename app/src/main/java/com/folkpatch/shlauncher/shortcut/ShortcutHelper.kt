package com.folkpatch.shlauncher.shortcut

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.folkpatch.shlauncher.MainActivity
import com.folkpatch.shlauncher.data.Entry
import java.io.File

object ShortcutHelper {
    const val ACTION_RUN = "com.folkpatch.shlauncher.action.RUN_ENTRY"
    const val EXTRA_ENTRY_ID = "entry_id"

    fun addToHome(context: Context, entry: Entry): Boolean {
        val icon = loadIcon(entry) ?: letterIcon(entry.displayName())
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_RUN
            putExtra(EXTRA_ENTRY_ID, entry.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val shortcut = ShortcutInfoCompat.Builder(context, "run_${entry.id}")
            .setShortLabel(entry.displayName().take(10))
            .setLongLabel(entry.displayName())
            .setIcon(IconCompat.createWithBitmap(icon))
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun loadIcon(entry: Entry): Bitmap? {
        val path = entry.iconPath ?: return null
        return runCatching {
            File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
        }.getOrNull()
    }

    fun letterIcon(name: String, size: Int = 192): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = colorFor(name)
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.25f, size * 0.25f, paint)

        paint.color = Color.WHITE
        paint.textSize = size * 0.45f
        paint.textAlign = Paint.Align.CENTER
        val letter = name.trim().take(1).uppercase().ifBlank { "?" }
        val fm = paint.fontMetrics
        val y = size / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(letter, size / 2f, y, paint)
        return bitmap
    }

    fun colorFor(name: String): Int {
        val palette = intArrayOf(
            0xFF6750A4.toInt(), 0xFF8B5CF6.toInt(), 0xFF0EA5E9.toInt(),
            0xFF10B981.toInt(), 0xFFF59E0B.toInt(), 0xFFEF4444.toInt(),
            0xFFEC4899.toInt(), 0xFF14B8A6.toInt(),
        )
        return palette[Math.floorMod(name.hashCode(), palette.size)]
    }
}

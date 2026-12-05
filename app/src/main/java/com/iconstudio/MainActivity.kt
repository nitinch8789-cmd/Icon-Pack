package com.iconstudio

import android.app.Activity
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Bundle
import android.content.pm.PackageManager
import android.widget.*
import android.graphics.Color
import android.view.View
import android.view.Gravity
import android.content.Intent

class MainActivity : Activity() {
    private data class AppItem(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)
    private val colors = listOf(Color.rgb(255,82,82), Color.rgb(255,171,64), Color.rgb(255,213,79), Color.rgb(102,187,106), Color.rgb(38,198,218), Color.rgb(66,165,245), Color.rgb(126,87,194), Color.rgb(236,64,122))
    private var selectedColor = 0
    private lateinit var list: LinearLayout
    private val selectedApps = linkedMapOf<String, AppItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(28, 24, 42)
        window.navigationBarColor = Color.rgb(28, 24, 42)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 24, 22, 16); setBackgroundColor(Color.rgb(18, 16, 28)) }
        root.addView(TextView(this).apply { text = "ICON STUDIO"; textSize = 26f; setTextColor(Color.WHITE); typeface = android.graphics.Typeface.DEFAULT_BOLD })
        root.addView(TextView(this).apply { text = "Colorful icons • Create your home screen"; textSize = 14f; setTextColor(Color.LTGRAY); setPadding(0,6,0,18) })
        val palette = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        colors.forEachIndexed { i, c ->
            val swatch = TextView(this).apply { text = "  "; textSize = 18f; setBackgroundColor(c); setPadding(9,9,9,9); setOnClickListener { selectedColor = i; Toast.makeText(this@MainActivity, "Color selected", Toast.LENGTH_SHORT).show() } }
            palette.addView(swatch, LinearLayout.LayoutParams(0, 44, 1f).apply { setMargins(3,3,3,12) })
        }
        root.addView(palette)
        root.addView(TextView(this).apply { text = "Select multiple apps, then create shortcuts"; setTextColor(Color.WHITE); textSize = 16f; setPadding(0,8,0,8) })
        root.addView(Button(this).apply { text = "CREATE SELECTED ICONS"; setOnClickListener { createSelectedShortcuts() } })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        loadApps()
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { ri -> try { AppItem(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, ri.loadIcon(pm)) } catch (_: Exception) { null } }
            .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }.forEach { app ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(10,8,10,8) }
                row.addView(ImageView(this).apply { setImageDrawable(app.icon) }, LinearLayout.LayoutParams(48,48))
                row.addView(TextView(this).apply { text = app.label; textSize = 16f; setTextColor(Color.WHITE); setPadding(14,0,8,0) }, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(CheckBox(this).apply { buttonTintList = android.content.res.ColorStateList.valueOf(Color.WHITE); setOnCheckedChangeListener { _, checked -> if (checked) selectedApps[app.packageName] = app else selectedApps.remove(app.packageName) } })
                row.addView(Button(this).apply { text = "Create"; setOnClickListener { createShortcut(app) } })
                list.addView(row)
                list.addView(View(this).apply { setBackgroundColor(0x33FFFFFF) }, LinearLayout.LayoutParams(-1,1))
            }
    }

    private fun createSelectedShortcuts() {
        if (selectedApps.isEmpty()) { Toast.makeText(this, "Select at least one app", Toast.LENGTH_SHORT).show(); return }
        val chosen = selectedApps.values.toList()
        selectedApps.clear()
        chosen.forEachIndexed { index, app ->
            window.decorView.postDelayed({ createShortcut(app) }, index * 900L)
        }
        Toast.makeText(this, "Shortcut requests sent. Approve the system prompts.", Toast.LENGTH_LONG).show()
    }

    private fun createShortcut(app: AppItem) {
        val launch = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        val shortcut = ShortcutInfo.Builder(this, "iconstudio_" + app.packageName.replace('.', '_') + "_" + selectedColor)
            .setShortLabel(app.label.take(10)).setLongLabel(app.label)
            .setIcon(Icon.createWithBitmap(makeBadge(app.label, colors[selectedColor])))
            .setIntent(launch).build()
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            manager.requestPinShortcut(shortcut, null)
            Toast.makeText(this, "Approve the shortcut prompt on your home screen", Toast.LENGTH_LONG).show()
        } else Toast.makeText(this, "Your launcher does not allow pinned shortcuts", Toast.LENGTH_LONG).show()
    }

    private fun makeBadge(label: String, color: Int): Bitmap {
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = color
        canvas.drawRoundRect(RectF(8f,8f,184f,184f),46f,46f,p)
        p.color = Color.WHITE; p.textAlign = Paint.Align.CENTER; p.textSize = 78f
        p.typeface = android.graphics.Typeface.create("sans-serif-rounded", android.graphics.Typeface.BOLD)
        canvas.drawText(label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",96f,122f,p)
        return bmp
    }
}

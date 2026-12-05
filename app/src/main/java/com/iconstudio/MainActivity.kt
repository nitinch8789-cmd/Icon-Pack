package com.iconstudio

import android.app.Activity
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import android.content.pm.PackageManager
import android.widget.*
import android.view.View
import android.view.Gravity
import android.content.Intent

class MainActivity : Activity() {
    private data class AppItem(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)
    private val colors = listOf(Color.rgb(255,82,82), Color.rgb(255,145,64), Color.rgb(255,196,61), Color.rgb(52,190,135), Color.rgb(28,190,205), Color.rgb(55,133,245), Color.rgb(126,87,220), Color.rgb(226,67,143))
    private var selectedColor = 0
    private lateinit var list: LinearLayout
    private val selectedApps = linkedMapOf<String, AppItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(20, 18, 34)
        window.navigationBarColor = Color.rgb(20, 18, 34)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(22, 24, 22, 16); setBackgroundColor(Color.rgb(18, 16, 30)) }
        root.addView(TextView(this).apply { text = "ICON STUDIO"; textSize = 27f; setTextColor(Color.WHITE); typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD) })
        root.addView(TextView(this).apply { text = "Premium gradient icons • Your home screen, redesigned"; textSize = 13f; setTextColor(0xFFB9B4CA.toInt()); setPadding(0,6,0,18) })
        val palette = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        colors.forEachIndexed { i, c ->
            val swatch = TextView(this).apply {
                text = if (selectedColor == i) "✓" else ""
                textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.RECTANGLE; cornerRadius = 18f; setColor(c); setStroke(if (selectedColor == i) 4 else 0, Color.WHITE) }
                setOnClickListener { selectedColor = i; for (j in 0 until palette.childCount) (palette.getChildAt(j) as TextView).text = if (j == i) "✓" else ""; Toast.makeText(this@MainActivity, "Icon color selected", Toast.LENGTH_SHORT).show() }
            }
            palette.addView(swatch, LinearLayout.LayoutParams(0, 42, 1f).apply { setMargins(3,3,3,12) })
        }
        root.addView(palette)
        root.addView(TextView(this).apply { text = "Choose apps"; setTextColor(Color.WHITE); textSize = 17f; typeface = android.graphics.Typeface.DEFAULT_BOLD; setPadding(0,8,0,8) })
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
                list.addView(View(this).apply { setBackgroundColor(0x22FFFFFF) }, LinearLayout.LayoutParams(-1,1))
            }
    }

    private fun createSelectedShortcuts() {
        if (selectedApps.isEmpty()) { Toast.makeText(this, "Select at least one app", Toast.LENGTH_SHORT).show(); return }
        val chosen = selectedApps.values.toList()
        selectedApps.clear()
        chosen.forEachIndexed { index, app -> window.decorView.postDelayed({ createShortcut(app) }, index * 1100L) }
        Toast.makeText(this, "Shortcut requests sent. Approve the system prompts.", Toast.LENGTH_LONG).show()
    }

    private fun createShortcut(app: AppItem) {
        val launch = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        val shortcut = ShortcutInfo.Builder(this, "iconstudio_" + app.packageName.replace('.', '_') + "_" + selectedColor)
            .setShortLabel(app.label.take(10)).setLongLabel(app.label)
            .setIcon(Icon.createWithBitmap(makePremiumIcon(app.icon, colors[selectedColor])))
            .setIntent(launch).build()
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            manager.requestPinShortcut(shortcut, null)
            Toast.makeText(this, "Approve the shortcut prompt on your home screen", Toast.LENGTH_LONG).show()
        } else Toast.makeText(this, "Your launcher does not allow pinned shortcuts", Toast.LENGTH_LONG).show()
    }

    private fun makePremiumIcon(appIcon: android.graphics.drawable.Drawable, base: Int): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(7f, 7f, 185f, 185f)
        val r = 48f
        val path = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
        val darker = android.graphics.Color.rgb((Color.red(base)*0.58f).toInt(), (Color.green(base)*0.58f).toInt(), (Color.blue(base)*0.58f).toInt())
        p.shader = LinearGradient(12f, 8f, 180f, 184f, intArrayOf(Color.rgb(minOf(255,Color.red(base)+48), minOf(255,Color.green(base)+48), minOf(255,Color.blue(base)+48)), base, darker), null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, p)
        p.shader = null
        // Soft glass highlight across the top of the tile
        p.color = 0x35FFFFFF
        canvas.drawRoundRect(RectF(16f, 15f, 176f, 83f), 38f, 38f, p)
        // Fine inner border
        p.color = 0x55FFFFFF
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.2f
        canvas.drawRoundRect(RectF(9f, 9f, 183f, 183f), 46f, 46f, p)
        p.style = Paint.Style.FILL
        // Preserve the real app artwork, framed as a crisp central glyph
        val iconBounds = RectF(43f, 43f, 149f, 149f)
        appIcon.setBounds(iconBounds.left.toInt(), iconBounds.top.toInt(), iconBounds.right.toInt(), iconBounds.bottom.toInt())
        canvas.save()
        val clip = Path().apply { addRoundRect(iconBounds, 27f, 27f, Path.Direction.CW) }
        canvas.clipPath(clip)
        appIcon.draw(canvas)
        canvas.restore()
        return bmp
    }
}

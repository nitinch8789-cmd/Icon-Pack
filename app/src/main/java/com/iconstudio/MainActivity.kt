package com.iconstudio

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.text.Editable
import android.text.TextWatcher

class MainActivity : Activity() {
    private data class AppItem(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)
    private val colors = listOf(
        Color.rgb(255, 92, 116), Color.rgb(255, 151, 76), Color.rgb(255, 198, 76),
        Color.rgb(49, 190, 143), Color.rgb(36, 190, 207), Color.rgb(67, 132, 255),
        Color.rgb(137, 98, 238), Color.rgb(229, 83, 166), Color.rgb(111, 126, 150)
    )
    private var selectedColor = 5
    private lateinit var list: LinearLayout
    private lateinit var search: EditText
    private lateinit var selectedLabel: TextView
    private lateinit var selectAll: TextView
    private val selectedApps = linkedMapOf<String, AppItem>()
    private val allApps = mutableListOf<AppItem>()

    private val bg = Color.rgb(13, 16, 29)
    private val panel = Color.rgb(25, 30, 49)
    private val muted = Color.rgb(164, 174, 198)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
        loadApps()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun gradient(a: Int, b: Int, radius: Int): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(a, b)).apply { cornerRadius = dp(radius).toFloat() }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(12))
            setBackgroundColor(bg)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandMark = TextView(this).apply {
            text = "✦"; textSize = 25f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = gradient(Color.rgb(71, 124, 255), Color.rgb(155, 83, 245), 16)
        }
        top.addView(brandMark, LinearLayout.LayoutParams(dp(48), dp(48)))
        val brandText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0) }
        brandText.addView(text("ICON STUDIO", 20f, Color.WHITE, true))
        brandText.addView(text("MAKE YOUR HOME SCREEN YOURS", 9f, muted, true).apply { setPadding(0, dp(3), 0, 0); letterSpacing = 0.08f })
        top.addView(brandText, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("V 2.0", 10f, Color.rgb(167, 190, 255), true).apply {
            setPadding(dp(10), dp(7), dp(10), dp(7)); background = rounded(Color.rgb(34, 48, 78), 20)
        })
        root.addView(top)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = gradient(Color.rgb(40, 62, 112), Color.rgb(72, 48, 112), 22)
        }
        hero.addView(text("A fresh look. One tap away.", 21f, Color.WHITE, true))
        hero.addView(text("Create beautiful custom shortcuts while keeping your Pixel launcher.", 12f, 0xFFE0E5FF.toInt()).apply { setPadding(0, dp(7), 0, dp(14)) })
        val heroBottom = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heroBottom.addView(text("✧  PREMIUM GRADIENT STYLE", 10f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        heroBottom.addView(text("PIXEL READY", 9f, Color.WHITE, true).apply {
            setPadding(dp(10), dp(6), dp(10), dp(6)); background = rounded(0x33FFFFFF, 20)
        })
        hero.addView(heroBottom)
        val heroParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(18) }
        root.addView(hero, heroParams)

        root.addView(text("01  CHOOSE YOUR STYLE", 11f, muted, true).apply { setPadding(dp(2), dp(20), 0, dp(10)); letterSpacing = 0.06f })
        val palette = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(5), dp(10), dp(5), dp(10)); background = rounded(panel, 17)
        }
        colors.forEachIndexed { i, c ->
            val swatch = TextView(this).apply {
                text = if (selectedColor == i) "✓" else ""
                textSize = 15f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL; setColor(c)
                    if (selectedColor == i) setStroke(dp(3), Color.WHITE)
                }
                elevation = if (selectedColor == i) dp(4).toFloat() else 0f
                setOnClickListener {
                    selectedColor = i
                    for (j in 0 until palette.childCount) (palette.getChildAt(j) as TextView).apply {
                        text = if (j == i) "✓" else ""
                        background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL; setColor(this@MainActivity.colors[j])
                            if (j == i) setStroke(dp(3), Color.WHITE)
                        }
                    }
                }
            }
            palette.addView(swatch, LinearLayout.LayoutParams(0, dp(32), 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
        root.addView(palette)

        val section = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(2), dp(20), dp(2), dp(10)) }
        section.addView(text("02  YOUR APPS", 11f, muted, true), LinearLayout.LayoutParams(0, -2, 1f))
        selectedLabel = text("0 selected", 11f, Color.rgb(169, 193, 255), true)
        section.addView(selectedLabel)
        root.addView(section)

        search = EditText(this).apply {
            hint = "Search installed apps"
            setHintTextColor(0xFF8994AD.toInt()); setTextColor(Color.WHITE); textSize = 14f
            setSingleLine(true); setPadding(dp(15), 0, dp(15), 0)
            background = rounded(panel, 14)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { bottomMargin = dp(8) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps() }
            override fun afterTextChanged(s: Editable?) {}
        })

        val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(2), 0, dp(8)) }
        selectAll = text("Select all", 12f, Color.rgb(172, 194, 255), true).apply {
            setPadding(dp(4), dp(8), dp(12), dp(8))
            setOnClickListener {
                val filtered = filteredApps()
                if (filtered.isNotEmpty() && filtered.all { selectedApps.containsKey(it.packageName) }) {
                    filtered.forEach { selectedApps.remove(it.packageName) }
                } else filtered.forEach { selectedApps[it.packageName] = it }
                renderApps()
            }
        }
        actions.addView(selectAll)
        actions.addView(text("  •  Tap Create for one app, or select several", 10f, muted))
        root.addView(actions)

        val scroll = ScrollView(this).apply { clipToPadding = false }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(0, dp(10), 0, 0)
        }
        val create = TextView(this).apply {
            text = "✦     CREATE SELECTED SHORTCUTS"
            textSize = 13f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            background = gradient(Color.rgb(64, 126, 255), Color.rgb(143, 83, 235), 16)
            setOnClickListener { createSelectedShortcuts() }
        }
        footer.addView(create, LinearLayout.LayoutParams(-1, dp(54)))
        footer.addView(text("Original app icons stay untouched • No extra launcher required", 10f, muted).apply {
            gravity = Gravity.CENTER; setPadding(0, dp(8), 0, 0)
        })
        root.addView(footer)
        setContentView(root)
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { ri ->
                try { AppItem(ri.loadLabel(pm).toString(), ri.activityInfo.packageName, ri.loadIcon(pm)) }
                catch (_: Exception) { null }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .forEach { allApps.add(it) }
        renderApps()
    }

    private fun filteredApps(): List<AppItem> {
        val q = if (::search.isInitialized) search.text.toString().trim().lowercase() else ""
        return allApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    private fun renderApps() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        val filtered = filteredApps()
        selectedLabel.text = "${selectedApps.size} selected"
        selectAll.text = if (filtered.isNotEmpty() && filtered.all { selectedApps.containsKey(it.packageName) }) "Clear selection" else "Select all"
        if (filtered.isEmpty()) {
            list.addView(text("No apps found", 14f, muted).apply { gravity = Gravity.CENTER; setPadding(0, dp(30), 0, dp(30)) })
            return
        }
        filtered.forEach { app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(11), dp(9), dp(9), dp(9))
                background = rounded(if (selectedApps.containsKey(app.packageName)) Color.rgb(37, 49, 77) else panel, 16)
            }
            row.addView(ImageView(this).apply {
                setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(43), dp(43)))
            val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(11), 0, dp(4), 0) }
            names.addView(text(app.label, 14f, Color.WHITE, true).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END })
            names.addView(text(app.packageName, 9f, muted).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.MIDDLE; setPadding(0, dp(3), 0, 0) })
            row.addView(names, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(CheckBox(this).apply {
                buttonTintList = android.content.res.ColorStateList.valueOf(Color.rgb(145, 174, 255))
                isChecked = selectedApps.containsKey(app.packageName)
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedApps[app.packageName] = app else selectedApps.remove(app.packageName)
                    selectedLabel.text = "${selectedApps.size} selected"
                    row.background = rounded(if (checked) Color.rgb(37, 49, 77) else panel, 16)
                    selectAll.text = if (filtered.isNotEmpty() && filtered.all { selectedApps.containsKey(it.packageName) }) "Clear selection" else "Select all"
                }
            })
            val make = TextView(this).apply {
                text = "Create"; textSize = 11f; typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER; setTextColor(Color.WHITE); background = rounded(Color.rgb(57, 105, 203), 11)
                setPadding(dp(11), dp(9), dp(11), dp(9)); setOnClickListener { showIconGallery(app) }
            }
            row.addView(make)
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        }
    }

    private fun createSelectedShortcuts() {
        if (selectedApps.isEmpty()) {
            Toast.makeText(this, "Select at least one app", Toast.LENGTH_SHORT).show()
            return
        }
        val chosen = selectedApps.values.toList()
        val options = iconStyles.map { it.title + " — " + it.subtitle }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("Choose style for all selected apps")
            .setItems(options) { _, which ->
                val style = iconStyles[which]
                selectedApps.clear()
                renderApps()
                chosen.forEachIndexed { index, app ->
                    window.decorView.postDelayed({ createShortcut(app, style) }, index * 1100L)
                }
                Toast.makeText(this, "Approve each shortcut prompt on your home screen.", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private data class IconStyle(val id: String, val title: String, val subtitle: String, val mode: Int)
    private val iconStyles = listOf(
        IconStyle("aurora","AURORA GLASS","Prism glow",0),
        IconStyle("mint","MINT GLASS","Fresh aqua",1),
        IconStyle("sunset","SUNSET GLASS","Warm coral",2),
        IconStyle("ocean","OCEAN GLASS","Blue prism",3),
        IconStyle("pastel","PINK PASTEL","Soft rose",4),
        IconStyle("coral","CORAL GLOW","Bright coral",5),
        IconStyle("emerald","EMERALD","Mint shine",6),
        IconStyle("violet","VIOLET","Purple haze",7),
        IconStyle("sunshine","SUNSHINE","Golden glow",8),
        IconStyle("ruby","RUBY","Red crystal",9),
        IconStyle("orchid","ORCHID","Pink violet",10),
        IconStyle("ice","ICE BLUE","Cool glass",11),
        IconStyle("amber","AMBER","Golden glass",12),
        IconStyle("prism","PRISM","Color fusion",13),
        IconStyle("aqua","AQUA","Ocean shine",14),
        IconStyle("neon","NEON MUSIC","Vivid glow",15)
    )

    private fun showIconGallery(app: AppItem) {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(bg)
        }
        content.addView(text("Choose an icon design", 20f, Color.WHITE, true))
        content.addView(text("${app.label} • 16 designs", 12f, muted).apply { setPadding(0, dp(5), 0, dp(12)) })
        val grid = GridLayout(this).apply { columnCount = 2 }
        iconStyles.forEach { style ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(12), dp(8), dp(12))
                background = rounded(panel, 16)
                setOnClickListener { createShortcut(app, style) }
            }
            tile.addView(ImageView(this).apply {
                setImageBitmap(makeStyledIcon(app.icon, colors[selectedColor], style.mode))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(76), dp(76)))
            tile.addView(text(style.title, 11f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
            tile.addView(text(style.subtitle, 10f, muted).apply { gravity = Gravity.CENTER })
            grid.addView(tile, GridLayout.LayoutParams().apply {
                width = 0
                height = -2
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        content.addView(grid)
        android.app.AlertDialog.Builder(this)
            .setView(ScrollView(this).apply { addView(content) })
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createShortcut(app: AppItem, style: IconStyle) {
        val launch = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        val shortcut = ShortcutInfo.Builder(this, "iconstudio_" + app.packageName.replace('.', '_') + "_" + style.id)
            .setShortLabel(app.label.take(10))
            .setLongLabel(app.label)
            .setIcon(Icon.createWithBitmap(makeStyledIcon(app.icon, colors[selectedColor], style.mode)))
            .setIntent(launch)
            .build()
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            manager.requestPinShortcut(shortcut, null)
            Toast.makeText(this, "Approve the shortcut prompt on your home screen", Toast.LENGTH_LONG).show()
        } else Toast.makeText(this, "Your launcher does not allow pinned shortcuts", Toast.LENGTH_LONG).show()
    }

    private fun makeStyledIcon(appIcon: android.graphics.drawable.Drawable, base: Int, mode: Int): Bitmap {
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(7f, 7f, 185f, 185f)
        val radius = if (mode == 5) 34f else 48f
        val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        val dark = Color.rgb((Color.red(base) * 0.48f).toInt(), (Color.green(base) * 0.48f).toInt(), (Color.blue(base) * 0.48f).toInt())
        val light = Color.rgb(minOf(255, Color.red(base) + 55), minOf(255, Color.green(base) + 55), minOf(255, Color.blue(base) + 55))
        val palettes = arrayOf(
            intArrayOf(0xFFB85CFF.toInt(),0xFF4737D9.toInt()),
            intArrayOf(0xFF72F0D0.toInt(),0xFF1497B8.toInt()),
            intArrayOf(0xFFFFB36B.toInt(),0xFFFF4D88.toInt()),
            intArrayOf(0xFF54C8FF.toInt(),0xFF6655E8.toInt()),
            intArrayOf(0xFFFF9BCB.toInt(),0xFF8C5BFF.toInt()),
            intArrayOf(0xFFFF8C78.toInt(),0xFFFF4E9B.toInt()),
            intArrayOf(0xFF5BE6B0.toInt(),0xFF16A8A4.toInt()),
            intArrayOf(0xFFBA83FF.toInt(),0xFF5B66E8.toInt()),
            intArrayOf(0xFFFFD66B.toInt(),0xFFFF8D55.toInt()),
            intArrayOf(0xFFFF765F.toInt(),0xFFE83278.toInt()),
            intArrayOf(0xFFFF8CC8.toInt(),0xFFB54FE8.toInt()),
            intArrayOf(0xFF65C9FF.toInt(),0xFF315FE2.toInt()),
            intArrayOf(0xFFFFB34F.toInt(),0xFFFF6A39.toInt()),
            intArrayOf(0xFFFFA56D.toInt(),0xFF8B4EEB.toInt()),
            intArrayOf(0xFF62E9D1.toInt(),0xFF2188D8.toInt()),
            intArrayOf(0xFFFF4FA8.toInt(),0xFF6E43E8.toInt())
        )
        val palette = palettes[mode.coerceIn(0, 15)]
        p.shader = LinearGradient(12f, 8f, 180f, 184f, palette, null, Shader.TileMode.CLAMP)
        canvas.drawPath(path, p)
        p.shader = null
        when (mode) {
            0 -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.WHITE
                canvas.drawRoundRect(RectF(12f, 12f, 180f, 180f), 46f, 46f, p)
                p.color = base; p.strokeWidth = 2.5f
                canvas.drawRoundRect(RectF(18f, 18f, 174f, 174f), 40f, 40f, p)
                p.style = Paint.Style.FILL
            }
            1, 4, 7 -> {
                p.color = 0x55FFFFFF
                canvas.drawRoundRect(RectF(14f, 12f, 178f, 82f), 40f, 40f, p)
                p.color = 0x55FFFFFF
                canvas.drawCircle(150f, 145f, 38f, p)
            }
            2 -> { p.color = base; canvas.drawCircle(96f, 96f, 69f, p) }
            3, 5 -> { p.color = 0xCCFFFFFF.toInt(); canvas.drawCircle(96f, 96f, 67f, p) }
            6 -> { p.color = dark; canvas.drawCircle(96f, 96f, 70f, p) }
        }
        val bounds = RectF(43f, 43f, 149f, 149f)
        appIcon.setBounds(43, 43, 149, 149)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(bounds, 27f, 27f, Path.Direction.CW) })
        appIcon.draw(canvas)
        canvas.restore()
        if (mode == 0 || mode == 1 || mode == 4 || mode == 7) {
            p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = 0xAAFFFFFF.toInt()
            canvas.drawRoundRect(RectF(9f, 9f, 183f, 183f), 47f, 47f, p)
            p.style = Paint.Style.FILL
        }
        return bmp
    }

}

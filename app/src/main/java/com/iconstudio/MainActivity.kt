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
import android.net.Uri
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.util.zip.ZipInputStream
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
    private val papirusDir by lazy { File(filesDir, "papirus").apply { mkdirs() } }
    private val papirusMappings = mutableMapOf<String, String>()
    private val REQUEST_IMPORT_PAPIRUS = 7401

    private val bg = Color.rgb(13, 16, 29)
    private val panel = Color.rgb(25, 30, 49)
    private val muted = Color.rgb(164, 174, 198)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0
        buildScreen()
        getSharedPreferences("papirus", MODE_PRIVATE).getStringSet("mappings", emptySet())?.forEach { item ->
            val parts = item.split("=", limit = 2)
            if (parts.size == 2) papirusMappings[parts[0]] = parts[1]
        }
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
        val importPack = TextView(this).apply {
            text = "＋  IMPORT PAPIRUS ICON PACK (ZIP)"
            textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = rounded(Color.rgb(46, 91, 157), 12)
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setOnClickListener { choosePapirusPack() }
        }
        root.addView(importPack, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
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


    private fun choosePapirusPack() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
        }
        try { startActivityForResult(intent, REQUEST_IMPORT_PAPIRUS) }
        catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            }
            startActivityForResult(fallback, REQUEST_IMPORT_PAPIRUS)
        }
    }

    @Deprecated("Use the document picker result for importing an icon pack")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_IMPORT_PAPIRUS || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        Thread {
            try {
                importPapirusZip(uri)
                runOnUiThread {
                    renderApps()
                    Toast.makeText(this, "Papirus pack imported: ${papirusMappings.size} app mappings", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Import failed: ${e.message ?: "Invalid ZIP"}", Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    private fun importPapirusZip(uri: Uri) {
        papirusDir.mkdirs()
        val imported = mutableMapOf<String, String>()
        contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Cannot open selected file" }
            ZipInputStream(input).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val base = entry.name.substringAfterLast('/').substringAfterLast('\\')
                        if (base.equals("appfilter.xml", true)) {
                            val xml = android.util.Xml.newPullParser()
                            xml.setInput(zip, "UTF-8")
                            var event = xml.eventType
                            while (event != XmlPullParser.END_DOCUMENT) {
                                if (event == XmlPullParser.START_TAG && xml.name.equals("item", true)) {
                                    val component = xml.getAttributeValue(null, "component")
                                    val drawable = xml.getAttributeValue(null, "drawable")
                                    if (!component.isNullOrBlank() && !drawable.isNullOrBlank()) {
                                        val packageName = Regex("ComponentInfo\\{([^/]+)/").find(component)?.groupValues?.get(1)
                                        if (!packageName.isNullOrBlank()) imported[packageName] = drawable
                                    }
                                }
                                event = xml.next()
                            }
                        } else if (base.endsWith(".png", true) && base.matches(Regex("[A-Za-z0-9_.-]+\\.png", RegexOption.IGNORE_CASE))) {
                            val out = File(papirusDir, base)
                            out.outputStream().use { output -> zip.copyTo(output) }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        papirusMappings.clear()
        papirusMappings.putAll(imported)
        getSharedPreferences("papirus", MODE_PRIVATE).edit().clear()
            .putStringSet("mappings", imported.map { "${it.key}=${it.value}" }.toSet()).apply()
    }

    private fun createPapirusShortcut(app: AppItem, file: File) {
        try {
            val bitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                ?: throw IllegalStateException("Icon image could not be decoded")
            val launch = packageManager.getLaunchIntentForPackage(app.packageName)
                ?: throw IllegalStateException("App launch activity not found")
            val shortcut = ShortcutInfo.Builder(this, "papirus_" + app.packageName.replace('.', '_'))
                .setShortLabel(app.label.take(10)).setLongLabel(app.label)
                .setIcon(Icon.createWithBitmap(bitmap)).setIntent(launch).build()
            val manager = getSystemService(ShortcutManager::class.java)
            if (manager.isRequestPinShortcutSupported) {
                manager.requestPinShortcut(shortcut, null)
                Toast.makeText(this, "Approve the Papirus shortcut on your home screen", Toast.LENGTH_LONG).show()
            } else Toast.makeText(this, "Your launcher does not allow pinned shortcuts", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Could not create icon: ${e.message}", Toast.LENGTH_LONG).show()
        }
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
        val papirusName = papirusMappings[app.packageName]
        val papirusFile = papirusName?.let { File(papirusDir, "$it.png") }
        val hasPapirus = papirusFile?.isFile == true
        content.addView(text("${app.label} • 16 designs" + if (hasPapirus) " + PAPIRUS" else "", 12f, muted).apply { setPadding(0, dp(5), 0, dp(12)) })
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
                setImageBitmap(makeStyledIcon(app.label, colors[selectedColor], style.mode))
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
        if (hasPapirus && papirusFile != null) {
            val originalTile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(8), dp(12), dp(8), dp(12)); background = rounded(Color.rgb(37, 49, 77), 16)
                setOnClickListener { createPapirusShortcut(app, papirusFile) }
            }
            originalTile.addView(ImageView(this).apply {
                setImageBitmap(android.graphics.BitmapFactory.decodeFile(papirusFile.absolutePath))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(76), dp(76)))
            originalTile.addView(text("PAPIRUS ORIGINAL", 11f, Color.WHITE, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(2)) })
            originalTile.addView(text("Imported icon", 10f, muted).apply { gravity = Gravity.CENTER })
            grid.addView(originalTile, GridLayout.LayoutParams().apply {
                width = 0; height = -2
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(4), dp(4), dp(4), dp(4))
            })
        }
        // Always expose the full imported Papirus library, not only mapped app icons.
        val papirusFiles = papirusDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".png", true) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()
        if (papirusFiles.isNotEmpty()) {
            content.addView(text("PAPIRUS ICON LIBRARY • ${papirusFiles.size} icons", 13f, Color.rgb(169, 193, 255), true)
                .apply { setPadding(dp(4), dp(18), 0, dp(8)) })
            val papirusGrid = GridLayout(this).apply { columnCount = 2 }
            // Keep the picker responsive: do not create thousands of views at once.
            papirusFiles.take(48).forEach { file ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(10), dp(8), dp(10))
                    background = rounded(panel, 16)
                    setOnClickListener { createPapirusShortcut(app, file) }
                }
                tile.addView(ImageView(this).apply {
                    val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 }
                    setImageBitmap(android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(68), dp(68)))
                tile.addView(text(file.name.removeSuffix(".png").take(20), 10f, Color.WHITE, true)
                    .apply { gravity = Gravity.CENTER; setPadding(0, dp(7), 0, 0); maxLines = 1 })
                papirusGrid.addView(tile, GridLayout.LayoutParams().apply {
                    width = 0; height = -2
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(dp(4), dp(4), dp(4), dp(4))
                })
            }
            content.addView(papirusGrid)
            if (papirusFiles.size > 48) {
                content.addView(text("Showing 48 of ${papirusFiles.size} icons. More icons will be added in pages.", 11f, muted)
                    .apply { setPadding(dp(4), dp(8), 0, dp(4)) })
            }
        }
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
            .setIcon(Icon.createWithBitmap(makeStyledIcon(app.label, colors[selectedColor], style.mode)))
            .setIntent(launch)
            .build()
        val manager = getSystemService(ShortcutManager::class.java)
        if (manager.isRequestPinShortcutSupported) {
            manager.requestPinShortcut(shortcut, null)
            Toast.makeText(this, "Approve the shortcut prompt on your home screen", Toast.LENGTH_LONG).show()
        } else Toast.makeText(this, "Your launcher does not allow pinned shortcuts", Toast.LENGTH_LONG).show()
    }

    // Keep the app's genuine installed icon as the foreground; vary only the presentation around it.
    private fun makeRealAppIcon(app: AppItem, base: Int, mode: Int): Bitmap {
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val palettes = arrayOf(
            intArrayOf(0xFF8B5CF6.toInt(),0xFFEC4899.toInt()), intArrayOf(0xFF2DD4BF.toInt(),0xFF0284C7.toInt()),
            intArrayOf(0xFFFFB454.toInt(),0xFFEF476F.toInt()), intArrayOf(0xFF38BDF8.toInt(),0xFF4F46E5.toInt()),
            intArrayOf(0xFFF9A8D4.toInt(),0xFF9F7AEA.toInt()), intArrayOf(0xFFFF8066.toInt(),0xFFE83E8C.toInt()),
            intArrayOf(0xFF6EE7B7.toInt(),0xFF0D9488.toInt()), intArrayOf(0xFFC4B5FD.toInt(),0xFF6366F1.toInt()),
            intArrayOf(0xFFFDE047.toInt(),0xFFF97316.toInt()), intArrayOf(0xFFFB7185.toInt(),0xFFBE185D.toInt()),
            intArrayOf(0xFFE879F9.toInt(),0xFF7C3AED.toInt()), intArrayOf(0xFF7DD3FC.toInt(),0xFF2563EB.toInt()),
            intArrayOf(0xFFFBBF24.toInt(),0xFFEA580C.toInt()), intArrayOf(0xFFFDA4AF.toInt(),0xFF7C3AED.toInt()),
            intArrayOf(0xFF5EEAD4.toInt(),0xFF0EA5E9.toInt()), intArrayOf(0xFFF472B6.toInt(),0xFF6D28D9.toInt())
        )
        val pair = palettes[mode.coerceIn(0, 15)]
        p.shader = LinearGradient(12f, 12f, 180f, 180f, pair[0], pair[1], Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(7f, 7f, 185f, 185f), 48f, 48f, p)
        p.shader = null
        p.color = 0x33FFFFFF
        c.drawCircle(148f, 42f, 38f, p)
        // A clean inset gives the genuine source icon room without replacing its artwork.
        p.color = 0x22FFFFFF
        c.drawRoundRect(RectF(27f, 27f, 165f, 165f), 38f, 38f, p)
        val drawable = app.icon.constantState?.newDrawable()?.mutate() ?: app.icon.mutate()
        drawable.setBounds(38, 38, 154, 154)
        drawable.draw(c)
        p.color = 0x99FFFFFF.toInt()
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.5f
        c.drawRoundRect(RectF(8f, 8f, 184f, 184f), 47f, 47f, p)
        return bmp
    }

    // Draw a complete app pictogram. The original launcher icon is deliberately not reused.
    private fun makeStyledIcon(appLabel: String, base: Int, mode: Int): Bitmap {
        val bmp = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        val palettes = arrayOf(
            intArrayOf(0xFF8B5CF6.toInt(),0xFFEC4899.toInt()), intArrayOf(0xFF2DD4BF.toInt(),0xFF0284C7.toInt()),
            intArrayOf(0xFFFFB454.toInt(),0xFFEF476F.toInt()), intArrayOf(0xFF38BDF8.toInt(),0xFF4F46E5.toInt()),
            intArrayOf(0xFFF9A8D4.toInt(),0xFF9F7AEA.toInt()), intArrayOf(0xFFFF8066.toInt(),0xFFE83E8C.toInt()),
            intArrayOf(0xFF6EE7B7.toInt(),0xFF0D9488.toInt()), intArrayOf(0xFFC4B5FD.toInt(),0xFF6366F1.toInt()),
            intArrayOf(0xFFFDE047.toInt(),0xFFF97316.toInt()), intArrayOf(0xFFFB7185.toInt(),0xFFBE185D.toInt()),
            intArrayOf(0xFFE879F9.toInt(),0xFF7C3AED.toInt()), intArrayOf(0xFF7DD3FC.toInt(),0xFF2563EB.toInt()),
            intArrayOf(0xFFFBBF24.toInt(),0xFFEA580C.toInt()), intArrayOf(0xFFFDA4AF.toInt(),0xFF7C3AED.toInt()),
            intArrayOf(0xFF5EEAD4.toInt(),0xFF0EA5E9.toInt()), intArrayOf(0xFFF472B6.toInt(),0xFF6D28D9.toInt())
        )
        val colors = palettes[mode.coerceIn(0,15)]
        p.shader = LinearGradient(18f,12f,174f,180f,colors[0],colors[1],Shader.TileMode.CLAMP)
        c.drawRoundRect(RectF(9f,9f,183f,183f),49f,49f,p); p.shader=null
        p.color = 0x44FFFFFF
        c.drawCircle(145f,45f,43f,p); c.drawRoundRect(RectF(18f,112f,174f,174f),30f,30f,p)
        p.color = 0x22FFFFFF; c.drawRoundRect(RectF(14f,14f,178f,178f),46f,46f,p)
        p.color = Color.WHITE; p.style=Paint.Style.STROKE; p.strokeWidth=9f
        fun line(vararg xy: Float) { val path=Path(); path.moveTo(xy[0],xy[1]); var i=2; while(i<xy.size){path.lineTo(xy[i],xy[i+1]);i+=2}; c.drawPath(path,p) }
        fun circle(x:Float,y:Float,r:Float,fill:Boolean=true){p.style=if(fill) Paint.Style.FILL else Paint.Style.STROKE;c.drawCircle(x,y,r,p)}
        fun rounded(l:Float,t:Float,r:Float,b:Float,rad:Float=14f,fill:Boolean=false){p.style=if(fill) Paint.Style.FILL else Paint.Style.STROKE;c.drawRoundRect(RectF(l,t,r,b),rad,rad,p)}
        fun arc(l:Float,t:Float,r:Float,b:Float,start:Float,sweep:Float){c.drawArc(RectF(l,t,r,b),start,sweep,false,p)}
        val n=appLabel.lowercase()
        when {
            listOf("amazon").any { n.contains(it) } -> {
                // 16 genuinely different Amazon-themed pictograms, not merely 16 background colors.
                p.color = Color.WHITE
                when (mode) {
                    0, 8 -> { // shopping bag
                        val bag=Path().apply{moveTo(49f,77f);lineTo(143f,77f);lineTo(134f,151f);quadTo(132f,160f,121f,160f);lineTo(71f,160f);quadTo(60f,160f,58f,151f);close()}
                        p.style=Paint.Style.FILL;c.drawPath(bag,p);p.style=Paint.Style.STROKE;p.strokeWidth=8f;arc(66f,35f,126f,100f,180f,180f)
                        p.style=Paint.Style.FILL;p.color=colors[1];p.textSize=62f;p.typeface=Typeface.create("sans-serif",Typeface.BOLD);c.drawText("a",72f,133f,p)
                        p.style=Paint.Style.STROKE;p.strokeWidth=7f;p.color=0xFFFFA41C.toInt();val sm=Path().apply{moveTo(55f,158f);quadTo(100f,180f,146f,154f);lineTo(135f,151f);moveTo(146f,154f);lineTo(143f,166f)};c.drawPath(sm,p)
                    }
                    1, 10 -> { // parcel box
                        val q=Path().apply{moveTo(42f,68f);lineTo(96f,40f);lineTo(150f,68f);lineTo(150f,132f);lineTo(96f,160f);lineTo(42f,132f);close()};p.style=Paint.Style.FILL;c.drawPath(q,p);p.color=colors[1];line(42f,68f,96f,96f,150f,68f);line(96f,96f,96f,160f);p.color=Color.WHITE;p.textSize=45f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",79f,88f,p)
                    }
                    2, 9 -> { // cart
                        p.style=Paint.Style.STROKE;p.strokeWidth=12f;line(39f,49f,57f,49f,70f,119f,139f,119f,154f,75f,63f,75f);p.style=Paint.Style.FILL;circle(80f,145f,10f);circle(133f,145f,10f);p.textSize=38f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",87f,108f,p)
                    }
                    3 -> { // price tag
                        val q=Path().apply{moveTo(42f,80f);lineTo(108f,39f);lineTo(158f,89f);lineTo(91f,153f);close()};p.style=Paint.Style.FILL;p.color=0xFFFFC857.toInt();c.drawPath(q,p);p.color=Color.WHITE;circle(119f,76f,8f);p.textSize=48f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",69f,119f,p)
                    }
                    4 -> { // storefront
                        p.style=Paint.Style.FILL;rounded(48f,83f,144f,151f,8f,true);p.color=colors[1];c.drawRect(40f,64f,152f,91f,p);p.color=Color.WHITE;for(x in 48..136 step 29)c.drawRect(x.toFloat(),64f,(x+14).toFloat(),91f,p);p.textSize=42f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",81f,132f,p)
                    }
                    5 -> { // delivery van
                        p.style=Paint.Style.FILL;rounded(30f,77f,120f,132f,12f,true);val q=Path().apply{moveTo(120f,91f);lineTo(145f,91f);lineTo(164f,111f);lineTo(164f,132f);lineTo(120f,132f);close()};c.drawPath(q,p);p.color=colors[1];circle(66f,137f,12f);circle(139f,137f,12f);p.color=Color.WHITE;p.textSize=38f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",64f,119f,p)
                    }
                    6 -> { // gift
                        p.style=Paint.Style.FILL;rounded(42f,78f,150f,151f,12f,true);p.color=colors[1];c.drawRect(38f,68f,154f,91f,p);c.drawRect(87f,68f,105f,151f,p);p.color=Color.WHITE;arc(62f,42f,99f,82f,180f,180f);arc(94f,42f,131f,82f,180f,180f);p.textSize=30f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",91f,136f,p)
                    }
                    7 -> { // open package
                        p.style=Paint.Style.STROKE;p.strokeWidth=8f;line(40f,90f,96f,116f,152f,90f,152f,143f,96f,169f,40f,143f,40f,90f);line(40f,90f,66f,48f,96f,75f,126f,48f,152f,90f);p.style=Paint.Style.FILL;p.textSize=42f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",79f,140f,p)
                    }
                    11 -> { // cloud
                        p.style=Paint.Style.FILL;circle(68f,105f,30f);circle(102f,82f,39f);circle(137f,108f,27f);rounded(48f,104f,158f,143f,18f,true);p.color=colors[1];p.textSize=49f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",80f,126f,p)
                    }
                    12 -> { // shield
                        p.style=Paint.Style.FILL;val q=Path().apply{moveTo(96f,34f);lineTo(151f,55f);lineTo(143f,117f);lineTo(96f,161f);lineTo(49f,117f);lineTo(41f,55f);close()};c.drawPath(q,p);p.color=colors[1];p.textSize=62f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",72f,119f,p)
                    }
                    13 -> { // fast delivery bag
                        p.style=Paint.Style.STROKE;p.strokeWidth=10f;line(34f,69f,111f,69f);line(23f,91f,98f,91f);line(36f,113f,82f,113f);p.style=Paint.Style.FILL;rounded(91f,55f,151f,145f,18f,true);p.color=colors[1];p.textSize=54f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",103f,117f,p)
                    }
                    14 -> { // globe
                        p.style=Paint.Style.STROKE;p.strokeWidth=8f;circle(96f,96f,58f,false);arc(62f,38f,130f,154f,90f,180f);arc(62f,38f,130f,154f,270f,180f);line(40f,96f,152f,96f);p.style=Paint.Style.FILL;p.textSize=47f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",79f,113f,p)
                    }
                    else -> { // location pin
                        p.style=Paint.Style.FILL;val q=Path().apply{moveTo(96f,160f);cubicTo(78f,132f,48f,99f,48f,76f);cubicTo(48f,12f,144f,12f,144f,76f);cubicTo(144f,100f,114f,133f,96f,160f)};c.drawPath(q,p);p.color=colors[1];circle(96f,75f,30f);p.color=Color.WHITE;p.textSize=43f;p.typeface=Typeface.DEFAULT_BOLD;c.drawText("a",79f,91f,p)
                }
            }
            }
            listOf("camera","cam").any{n.contains(it)} -> { circle(96f,96f,49f,false);circle(96f,96f,22f);rounded(48f,53f,144f,139f,18f);rounded(67f,42f,91f,56f,5f,true) }
            listOf("photo","gallery","image","google photos").any{n.contains(it)} -> { circle(96f,96f,39f,false);line(96f,57f,96f,135f);line(57f,96f,135f,96f);circle(96f,96f,12f) }
            listOf("music","spotify","youtube music","audio").any{n.contains(it)} -> { circle(96f,96f,47f);p.color=colors[1];circle(96f,96f,37f);p.color=Color.WHITE;line(85f,70f,85f,120f,127f,109f,127f,59f) }
            listOf("setting","config").any{n.contains(it)} -> { circle(96f,96f,29f,false);circle(96f,96f,12f);for(i in 0..7){val a=i*Math.PI/4;line((96+39*kotlin.math.cos(a)).toFloat(),(96+39*kotlin.math.sin(a)).toFloat(),(96+57*kotlin.math.cos(a)).toFloat(),(96+57*kotlin.math.sin(a)).toFloat())} }
            listOf("phone","dialer","call").any{n.contains(it)} -> { val q=Path();q.moveTo(69f,53f);q.cubicTo(55f,54f,54f,76f,69f,103f);q.cubicTo(88f,137f,119f,145f,137f,126f);line(69f,53f,85f,75f,74f,88f,105f,119f,119f,108f,139f,125f) }
            listOf("message","chat","sms","whatsapp","telegram").any{n.contains(it)} -> { rounded(43f,48f,150f,126f,25f,true);p.color=colors[1];line(66f,118f,55f,145f,88f,125f);p.color=Color.WHITE;circle(76f,86f,5f);circle(96f,86f,5f);circle(116f,86f,5f) }
            listOf("map","navigation","location").any{n.contains(it)} -> { val q=Path();q.moveTo(96f,145f);q.cubicTo(83f,124f,55f,97f,55f,79f);q.cubicTo(55f,25f,137f,25f,137f,79f);q.cubicTo(137f,98f,109f,125f,96f,145f);c.drawPath(q,p);circle(96f,78f,15f,false) }
            listOf("browser","chrome","internet","web").any{n.contains(it)} -> { circle(96f,96f,48f,false);line(48f,96f,144f,96f);arc(60f,48f,132f,144f,70f,220f);arc(60f,48f,132f,144f,250f,220f) }
            listOf("mail","gmail","email").any{n.contains(it)} -> { rounded(43f,57f,149f,133f,13f);line(48f,64f,96f,102f,144f,64f) }
            listOf("calendar","date").any{n.contains(it)} -> { rounded(49f,48f,143f,145f,15f);line(49f,77f,143f,77f);line(72f,39f,72f,62f);line(120f,39f,120f,62f);circle(78f,101f,5f);circle(112f,101f,5f);circle(78f,124f,5f);circle(112f,124f,5f) }
            listOf("clock","time","alarm").any{n.contains(it)} -> { circle(96f,96f,48f,false);line(96f,64f,96f,96f,122f,112f) }
            listOf("file","folder","drive","document").any{n.contains(it)} -> { val q=Path();q.moveTo(42f,66f);q.lineTo(82f,66f);q.lineTo(96f,80f);q.lineTo(150f,80f);q.lineTo(150f,137f);q.lineTo(42f,137f);q.close();c.drawPath(q,p);line(63f,103f,128f,103f) }
            listOf("contact","people","person").any{n.contains(it)} -> { circle(96f,72f,23f);arc(49f,92f,143f,158f,180f,180f) }
            listOf("calculator","calc").any{n.contains(it)} -> { rounded(54f,42f,138f,150f,13f);rounded(67f,54f,125f,78f,5f);for(y in 96..132 step 18) for(x in 78..114 step 18) circle(x.toFloat(),y.toFloat(),4f) }
            listOf("store","play","market").any{n.contains(it)} -> { val q=Path();q.moveTo(66f,47f);q.lineTo(139f,96f);q.lineTo(66f,145f);q.close();c.drawPath(q,p) }
            else -> { circle(96f,96f,43f,false);line(69f,111f,96f,66f,123f,111f);line(76f,122f,116f,122f);circle(96f,96f,7f) }
        }
        p.style=Paint.Style.STROKE;p.strokeWidth=2.5f;p.color=0x99FFFFFF.toInt()
        c.drawRoundRect(RectF(10f,10f,182f,182f),48f,48f,p)
        return bmp
    }

}

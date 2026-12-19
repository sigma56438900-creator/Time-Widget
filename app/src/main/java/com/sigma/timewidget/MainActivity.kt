package com.sigma.timewidget

import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("widget_settings", MODE_PRIVATE) }
    private lateinit var previewTime: TextView
    private lateinit var previewDate: TextView
    private lateinit var previewCard: LinearLayout
    private lateinit var themeContainer: LinearLayout
    private lateinit var formatButton: Button
    private lateinit var dateSwitch: Switch
    private lateinit var opacityLabel: TextView
    private var selectedTheme = "neon"

    private val themes = listOf(
        Theme("neon", "NEON", "Фиолетовый неон", 0xFF090D2B.toInt(), 0xFFF5F2FF.toInt(), 0xFF8A42FF.toInt(), 0xFF00D9FF.toInt()),
        Theme("minimal", "MINIMAL", "Чистый и спокойный", 0xFFEEF3FF.toInt(), 0xFF14213D.toInt(), 0xFF4D8DFF.toInt(), 0xFF9ABEFF.toInt()),
        Theme("glass", "GLASS", "Холодное стекло", 0xCC153B62.toInt(), Color.WHITE, 0xFF40C9FF.toInt(), 0xFF9BEAFF.toInt()),
        Theme("retro", "RETRO", "Цифровой ретро", 0xFF071B12.toInt(), 0xFFB5FFC7.toInt(), 0xFF39D879.toInt(), 0xFF8BFFAD.toInt())
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedTheme = prefs.getString("theme", "neon") ?: "neon"
        window.statusBarColor = Color.rgb(5, 8, 27)
        window.navigationBarColor = Color.rgb(5, 8, 27)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            window.decorView.systemUiVisibility = 0
        }
        buildScreen()
        refreshPreview()
        checkExactAlarmAccess()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(5, 8, 27))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
        }
        scroll.addView(content)

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val logo = TextView(this).apply {
            text = "◷"
            textSize = 31f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = gradient(intArrayOf(0xFF00C8FF.toInt(), 0xFF5146FF.toInt(), 0xFFB52DFF.toInt()), dp(22).toFloat())
        }
        top.addView(logo, LinearLayout.LayoutParams(dp(58), dp(58)))
        val titleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        titleBlock.addView(text("Time Widget", 21f, Color.WHITE, true))
        titleBlock.addView(text("Часы для главного экрана", 12f, 0xFF9CA8D0.toInt()))
        top.addView(titleBlock, LinearLayout.LayoutParams(0, -2, 1f))
        content.addView(top)

        content.addView(text("Твоё время. Твой стиль.", 27f, Color.WHITE, true), params(0, 22, 0, 3))
        content.addView(text("Настрой часы на главном экране", 14f, 0xFFA8B1D0.toInt()), params(0, 0, 0, 18))

        previewCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(17), dp(17), dp(17), dp(17))
            background = gradient(intArrayOf(0xFF111C4B.toInt(), 0xFF101238.toInt(), 0xFF24104D.toInt()), dp(25).toFloat(), 0xFF6354FF.toInt(), dp(1))
        }
        val previewCaption = text("ПРЕДПРОСМОТР ВИДЖЕТА", 10f, 0xFFB8C5FF.toInt(), true).apply { letterSpacing = 0.13f }
        previewCard.addView(previewCaption)
        previewTime = text("--:--", 48f, Color.WHITE, true).apply { gravity = Gravity.CENTER; includeFontPadding = false }
        previewCard.addView(previewTime, params(0, 4, 0, 0))
        previewDate = text("Загрузка даты", 13f, 0xFFD6DDF7.toInt()).apply { gravity = Gravity.CENTER }
        previewCard.addView(previewDate, params(0, 0, 0, 1))
        content.addView(previewCard, params(0, 0, 0, 22))

        content.addView(sectionTitle("Выбери оформление"))
        themeContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(themeContainer, params(0, 0, 0, 20))
        buildThemeButtons()

        content.addView(sectionTitle("Параметры часов"))
        val settings = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = solid(0xFF111631.toInt(), dp(22).toFloat(), 0xFF252D58.toInt())
            setPadding(dp(15), dp(7), dp(15), dp(7))
        }
        formatButton = Button(this).apply {
            isAllCaps = false
            textSize = 14f
            setTextColor(Color.WHITE)
            background = solid(0xFF25234F.toInt(), dp(14).toFloat())
            setOnClickListener {
                prefs.edit().putBoolean("24h", !prefs.getBoolean("24h", true)).apply()
                updateFormatLabel()
                refreshPreview()
            }
        }
        settings.addView(settingRow("Формат времени", "12 или 24 часа", formatButton), params(0, 5, 0, 8))

        dateSwitch = Switch(this).apply {
            text = "Показывать дату"
            textSize = 14f
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("show_date", true)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("show_date", checked).apply()
                refreshPreview()
            }
        }
        settings.addView(dateSwitch, params(0, 4, 0, 4))
        opacityLabel = text("Прозрачность фона: 90%", 13f, 0xFFE2E7FF.toInt())
        settings.addView(opacityLabel, params(0, 7, 0, 0))
        val opacity = SeekBar(this).apply {
            max = 55
            progress = prefs.getInt("opacity", 90).coerceIn(45, 100) - 45
            progressTintList = android.content.res.ColorStateList.valueOf(0xFF8650FF.toInt())
            thumbTintList = android.content.res.ColorStateList.valueOf(0xFFB44CFF.toInt())
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    val value = progress + 45
                    opacityLabel.text = "Прозрачность фона: $value%"
                    prefs.edit().putInt("opacity", value).apply()
                    refreshPreview()
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        settings.addView(opacity, params(0, 0, 0, 5))
        content.addView(settings, params(0, 0, 0, 18))

        val apply = Button(this).apply {
            text = "✓   ПРИМЕНИТЬ ДИЗАЙН"
            textSize = 15f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = gradient(intArrayOf(0xFF087DFF.toInt(), 0xFF633BFF.toInt(), 0xFFC52DDF.toInt()), dp(18).toFloat())
            minHeight = dp(54)
            setOnClickListener {
                TimeWidgetProvider.updateAll(this@MainActivity)
                Toast.makeText(this@MainActivity, "Дизайн виджета обновлён", Toast.LENGTH_SHORT).show()
            }
        }
        content.addView(apply, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(2) })
        content.addView(text("Часовой пояс  ·  Europe/Minsk · Беларусь", 12f, 0xFF9AA5C9.toInt()).apply { gravity = Gravity.CENTER }, params(0, 15, 0, 0))

        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        updateFormatLabel()
    }

    private fun buildThemeButtons() {
        themeContainer.removeAllViews()
        themes.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { theme ->
                val selected = theme.id == selectedTheme
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(9), dp(10), dp(9), dp(10))
                    val tileColors = when (theme.id) {
                        "minimal" -> intArrayOf(0xFFF2F6FF.toInt(), 0xFFDCE8FF.toInt())
                        "glass" -> intArrayOf(0xFF245A82.toInt(), 0xFF102D55.toInt())
                        "retro" -> intArrayOf(0xFF071B12.toInt(), 0xFF0C3922.toInt())
                        else -> intArrayOf(0xFF111B55.toInt(), 0xFF29104F.toInt())
                    }
                    background = gradient(
                        tileColors,
                        dp(18).toFloat(),
                        if (selected) theme.accent else 0xFF30365F.toInt(),
                        if (selected) dp(2) else dp(1)
                    )
                    setOnClickListener {
                        selectedTheme = theme.id
                        prefs.edit().putString("theme", selectedTheme).apply()
                        buildThemeButtons()
                        refreshPreview()
                    }
                }
                val sample = text("14:37", 25f, theme.text, true).apply {
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                }
                tile.addView(sample)
                tile.addView(text("Сб, 19 дек.", 10f, theme.text).apply {
                    gravity = Gravity.CENTER
                })
                val name = text((if (selected) "✓  " else "") + theme.title, 12f,
                    theme.text, true).apply { gravity = Gravity.CENTER }
                tile.addView(name, params(0, 7, 0, 0))
                row.addView(tile, LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    setMargins(dp(3), dp(4), dp(5), dp(7))
                })
            }
            themeContainer.addView(row)
        }
    }

    private fun updateFormatLabel() {
        if (::formatButton.isInitialized) {
            formatButton.text = if (prefs.getBoolean("24h", true)) "24 часа  ▾" else "12 часов  ▾"
        }
    }

    private fun refreshPreview() {
        if (!::previewTime.isInitialized) return
        val theme = themes.firstOrNull { it.id == selectedTheme } ?: themes[0]
        val now = ZonedDateTime.now(ZoneId.of("Europe/Minsk"))
        val pattern = if (prefs.getBoolean("24h", true)) "HH:mm" else "hh:mm a"
        previewTime.text = now.format(DateTimeFormatter.ofPattern(pattern, Locale("ru")))
        previewTime.setTextColor(theme.text)
        previewDate.text = now.format(DateTimeFormatter.ofPattern("EEE, d MMMM", Locale("ru"))
            .withLocale(Locale("ru"))) + "  ·  Беларусь"
        previewDate.visibility = if (prefs.getBoolean("show_date", true)) View.VISIBLE else View.GONE
        previewCard.background = if (theme.id == "minimal") {
            gradient(intArrayOf(0xFFF2F6FF.toInt(), 0xFFE0EAFF.toInt()), dp(25).toFloat(), theme.accent, dp(1))
        } else {
            gradient(intArrayOf(theme.accent, theme.background, theme.background, 0xFF16113D.toInt()), dp(25).toFloat(), theme.secondaryAccent, dp(1))
        }
        opacityLabel.text = "Прозрачность фона: ${prefs.getInt("opacity", 90)}%"
    }

    private fun checkExactAlarmAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) return
        AlertDialog.Builder(this)
            .setTitle("Точное обновление времени")
            .setMessage("Чтобы виджет обновлялся вовремя, Android должен разрешить точные будильники. Интернет и GPS не нужны.")
            .setPositiveButton("Открыть настройки") { _, _ ->
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
            }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun sectionTitle(value: String) = text(value, 18f, Color.WHITE, true).apply {
        setPadding(dp(2), dp(3), 0, dp(9))
    }

    private fun settingRow(title: String, subtitle: String, action: View): LinearLayout {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val labels = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        labels.addView(text(title, 14f, Color.WHITE, true))
        labels.addView(text(subtitle, 11f, 0xFF9CA6C7.toInt()))
        row.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(action, LinearLayout.LayoutParams(dp(132), dp(44)))
        return row
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun solid(color: Int, radius: Float, stroke: Int = Color.TRANSPARENT) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT) setStroke(dp(1), stroke)
        }

    private fun gradient(colors: IntArray, radius: Float, stroke: Int = Color.TRANSPARENT, strokeWidth: Int = 0) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            cornerRadius = radius
            if (stroke != Color.TRANSPARENT && strokeWidth > 0) setStroke(strokeWidth, stroke)
        }

    private fun params(left: Int, top: Int, right: Int, bottom: Int) =
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(left), dp(top), dp(right), dp(bottom))
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    data class Theme(
        val id: String,
        val title: String,
        val subtitle: String,
        val background: Int,
        val text: Int,
        val accent: Int,
        val secondaryAccent: Int
    )
}

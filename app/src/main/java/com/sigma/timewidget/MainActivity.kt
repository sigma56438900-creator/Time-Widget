package com.sigma.timewidget

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Build
import android.provider.Settings
import android.net.Uri
import android.app.AlarmManager
import android.app.AlertDialog
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("widget_settings", MODE_PRIVATE) }
    private lateinit var previewTime: TextView
    private lateinit var previewDate: TextView
    private lateinit var themeContainer: LinearLayout
    private lateinit var formatButton: Button
    private lateinit var dateSwitch: Switch
    private lateinit var opacityLabel: TextView
    private var selectedTheme = "neon"
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRefresh = object : Runnable {
        override fun run() {
            refreshPreview()
            val now = System.currentTimeMillis()
            clockHandler.postDelayed(this, 60_000L - (now % 60_000L) + 250L)
        }
    }
    private val themes = listOf(
        Theme("neon", "NEON", 0xFF21164B.toInt(), 0xFFE9D7FF.toInt(), 0xFF9D4DFF.toInt(), "Фиолетовое свечение"),
        Theme("minimal", "MINIMAL", 0xFFF0F4FF.toInt(), 0xFF14213D.toInt(), 0xFF4D8DFF.toInt(), "Чистый светлый стиль"),
        Theme("glass", "GLASS", 0xCC123C63.toInt(), 0xFFFFFFFF.toInt(), 0xFF40C9FF.toInt(), "Холодное стекло"),
        Theme("retro", "RETRO", 0xFF071B12.toInt(), 0xFF65FF91.toInt(), 0xFF19C85A.toInt(), "Зелёные цифровые часы")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedTheme = prefs.getString("theme", "neon") ?: "neon"
        buildScreen()
        refreshPreview()
    }

    override fun onResume() {
        super.onResume()
        refreshPreview()
        clockHandler.removeCallbacks(clockRefresh)
        val now = System.currentTimeMillis()
        clockHandler.postDelayed(clockRefresh, 60_000L - (now % 60_000L) + 250L)
        checkExactAlarmAccess()
    }

    override fun onPause() {
        clockHandler.removeCallbacks(clockRefresh)
        super.onPause()
    }

    private fun checkExactAlarmAccess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        if (alarmManager.canScheduleExactAlarms()) return
        AlertDialog.Builder(this)
            .setTitle("Точное обновление времени")
            .setMessage("Чтобы виджет переключал минуты максимально точно, Android должен разрешить точные будильники. Интернет и GPS не нужны.")
            .setPositiveButton("Открыть настройки") { _, _ ->
                startActivity(Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                ))
            }
            .setNegativeButton("Позже", null)
            .show()
    }

    private fun buildScreen() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(24))
            setBackgroundColor(Color.rgb(8, 10, 25))
        }
        val scroll = ScrollView(this).apply { isFillViewport = true }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)

        val header = TextView(this).apply {
            text = "TIME WIDGET"
            textSize = 12f
            letterSpacing = 0.22f
            setTextColor(0xFFB88CFF.toInt())
            typeface = Typeface.DEFAULT_BOLD
        }
        content.addView(header)
        content.addView(label("Твоё время. Твой стиль.", 27f, Color.WHITE, true), margin(0, 5, 0, 4))
        content.addView(label("Настрой часы на главном экране", 14f, 0xFF9BA5C5.toInt()), margin(0, 0, 0, 20))

        val previewCard = card(0xFF171B39.toInt())
        previewCard.addView(label("ПРЕДПРОСМОТР", 11f, 0xFFB7A0E8.toInt(), true), margin(0, 0, 0, 10))
        previewTime = label("--:--", 48f, Color.WHITE, true).apply { gravity = Gravity.CENTER }
        previewDate = label("Загрузка даты", 14f, 0xFFD4D8EA.toInt()).apply { gravity = Gravity.CENTER }
        previewCard.addView(previewTime)
        previewCard.addView(previewDate, margin(0, 2, 0, 8))
        content.addView(previewCard, margin(0, 0, 0, 20))

        content.addView(sectionTitle("Выбери оформление"))
        themeContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        themes.chunked(2).forEach { pair ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { theme ->
                val button = Button(this).apply {
                    text = theme.title + "\n" + theme.subtitle
                    textSize = 12f
                    isAllCaps = false
                    setTextColor(theme.textColor)
                    setBackgroundColor(theme.background)
                    setOnClickListener {
                        selectedTheme = theme.id
                        prefs.edit().putString("theme", selectedTheme).apply()
                        refreshPreview()
                        buildThemeButtons()
                    }
                }
                line.addView(button, LinearLayout.LayoutParams(0, dp(82), 1f).apply {
                    setMargins(dp(3), dp(3), dp(3), dp(3))
                })
            }
            themeContainer.addView(line)
        }
        content.addView(themeContainer, margin(0, 0, 0, 18))
        buildThemeButtons()

        content.addView(sectionTitle("Параметры часов"))
        formatButton = Button(this).apply {
            isAllCaps = false
            setOnClickListener {
                val next = !(prefs.getBoolean("24h", true))
                prefs.edit().putBoolean("24h", next).apply()
                updateFormatLabel()
                refreshPreview()
            }
        }
        content.addView(settingRow("Формат времени", "Нажми, чтобы переключить", formatButton))
        dateSwitch = Switch(this).apply {
            text = "Показывать дату"
            setTextColor(Color.WHITE)
            isChecked = prefs.getBoolean("show_date", true)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("show_date", checked).apply()
                refreshPreview()
            }
        }
        content.addView(dateSwitch, margin(4, 12, 4, 12))

        opacityLabel = label("Прозрачность фона: 90%", 14f, Color.WHITE)
        content.addView(opacityLabel, margin(0, 8, 0, 4))
        val opacity = SeekBar(this).apply {
            max = 55
            progress = prefs.getInt("opacity", 90).coerceIn(45, 100) - 45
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
        content.addView(opacity)

        val apply = Button(this).apply {
            text = "✓   ПРИМЕНИТЬ ДИЗАЙН"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(0xFF793DFF.toInt())
            setOnClickListener {
                TimeWidgetProvider.updateAll(this@MainActivity)
                android.widget.Toast.makeText(this@MainActivity, "Дизайн виджета обновлён", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        content.addView(apply, LinearLayout.LayoutParams(-1, dp(54)).apply { topMargin = dp(18) })
        content.addView(label("Часовой пояс: Europe/Minsk · Беларусь", 12f, 0xFF7F89A9.toInt()), margin(0, 16, 0, 0))

        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        updateFormatLabel()
    }

    private fun buildThemeButtons() {
        for (i in 0 until themeContainer.childCount) {
            val row = themeContainer.getChildAt(i) as LinearLayout
            for (j in 0 until row.childCount) {
                val theme = themes[i * 2 + j]
                val button = row.getChildAt(j) as Button
                button.text = (if (theme.id == selectedTheme) "✓  " else "") + theme.title + "\n" + theme.subtitle
                button.alpha = if (theme.id == selectedTheme) 1f else 0.72f
            }
        }
    }

    private fun updateFormatLabel() {
        formatButton.text = if (prefs.getBoolean("24h", true)) "24 часа  •  переключить" else "12 часов  •  переключить"
    }

    private fun refreshPreview() {
        if (!::previewTime.isInitialized) return
        val theme = themes.firstOrNull { it.id == selectedTheme } ?: themes[0]
        val now = ZonedDateTime.now(ZoneId.of("Europe/Minsk"))
        val pattern = if (prefs.getBoolean("24h", true)) "HH:mm" else "hh:mm a"
        previewTime.text = now.format(DateTimeFormatter.ofPattern(pattern, Locale("ru")))
        previewTime.setTextColor(theme.textColor)
        previewDate.text = now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("ru")))
            .replaceFirstChar { it.uppercase(Locale("ru")) } + " · Минск"
        previewDate.visibility = if (prefs.getBoolean("show_date", true)) View.VISIBLE else View.GONE
        previewCardBackground(theme.background)
    }

    private fun previewCardBackground(color: Int) {
        (previewTime.parent as? LinearLayout)?.setBackgroundColor(color)
    }

    private fun sectionTitle(value: String) = label(value, 18f, Color.WHITE, true).also {
        it.setPadding(0, dp(4), 0, dp(8))
    }

    private fun settingRow(title: String, subtitle: String, action: View): LinearLayout {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val text = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        text.addView(label(title, 15f, Color.WHITE, true))
        text.addView(label(subtitle, 11f, 0xFF8993B2.toInt()))
        row.addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(action)
        return row
    }

    private fun card(color: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        setBackgroundColor(color)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun margin(left: Int, top: Int, right: Int, bottom: Int) =
        LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(left), dp(top), dp(right), dp(bottom))
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    data class Theme(val id: String, val title: String, val background: Int, val textColor: Int, val accent: Int, val subtitle: String)
}

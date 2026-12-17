package com.example.agua

import android.Manifest
import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var countText: TextView
    private lateinit var litersText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var historyBox: LinearLayout
    private lateinit var vasosStatText: TextView
    private lateinit var remainingStatText: TextView

    private val bg = Color.rgb(14, 11, 29)
    private val panel = Color.rgb(29, 25, 49)
    private val white = Color.rgb(247, 245, 255)
    private val muted = Color.rgb(166, 158, 190)
    private val aqua = Color.rgb(91, 222, 218)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        Agua.canal(this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(30))
            setBackgroundColor(bg)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
            addView(page)
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(label("◉  AQUA", 14, aqua, true), LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(label("HÁBITO DIARIO", 10, muted, true))
        page.addView(top)
        page.addView(label("Cuida tu\nhidratación.", 30, white, true).apply {
            setLineSpacing(dp(1).toFloat(), 1f)
            setPadding(0, dp(22), 0, dp(7))
        })
        page.addView(label("Pequeños hábitos, grandes cambios.", 14, muted, false).apply {
            setPadding(0, 0, 0, dp(22))
        })

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(22))
            background = gradient(Color.rgb(107, 45, 190), Color.rgb(37, 34, 91), 26)
            elevation = dp(5).toFloat()
        }
        page.addView(hero, params(LinearLayout.LayoutParams.MATCH_PARENT, -2))
        hero.addView(label("PROGRESO DE HOY", 11, Color.rgb(220, 205, 255), true))
        countText = label("0 / 8", 42, white, true).apply { setPadding(0, dp(12), 0, 0) }
        hero.addView(countText)
        litersText = label("0.00 L registrados", 14, Color.rgb(220, 213, 244), false).apply {
            setPadding(0, dp(2), 0, dp(20))
        }
        hero.addView(litersText)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = Agua.META
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(aqua)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(75, 66, 119))
        }
        hero.addView(progress, params(LinearLayout.LayoutParams.MATCH_PARENT, dp(9)))
        statusText = label("¡Empieza con tu primer vaso!", 13, Color.rgb(226, 221, 247), false).apply {
            setPadding(0, dp(15), 0, 0)
        }
        hero.addView(statusText)

        val add = Button(this).apply {
            text = "＋   Registrar un vaso"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.rgb(12, 37, 47))
            typeface = Typeface.DEFAULT_BOLD
            background = gradient(Color.rgb(104, 235, 218), Color.rgb(66, 190, 203), 18)
            elevation = dp(3).toFloat()
            setOnClickListener {
                Agua.agregarVaso(this@MainActivity)
                refrescar()
            }
        }
        page.addView(add, LinearLayout.LayoutParams.MATCH_PARENT, dp(56).apply { })
        (add.layoutParams as LinearLayout.LayoutParams).topMargin = dp(18)
        (add.layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(26)

        page.addView(label("Tu resumen", 20, white, true))
        page.addView(label("Tu actividad de hoy", 13, muted, false).apply {
            setPadding(0, dp(4), 0, dp(13))
        })

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val stat1 = statCard("💧", "Vasos", "0", aqua)
        val stat2 = statCard("◷", "Por completar", "8", Color.rgb(190, 147, 255))
        stats.addView(stat1, LinearLayout.LayoutParams(0, dp(104), 1f).apply { marginEnd = dp(7) })
        stats.addView(stat2, LinearLayout.LayoutParams(0, dp(104), 1f).apply { marginStart = dp(7) })
        page.addView(stats)

        page.addView(label("Historial", 20, white, true).apply { setPadding(0, dp(25), 0, dp(12)) })
        historyBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(5), dp(16), dp(5))
            background = solid(panel, 20)
        }
        page.addView(historyBox, params(LinearLayout.LayoutParams.MATCH_PARENT, -2))
        page.addView(label("Cada vaso cuenta · 250 ml por registro", 12, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, 0)
        })

        setContentView(scroll)
        refrescar()
        window.decorView.post { solicitarPermisoNotificaciones() }
    }


    private fun solicitarPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT < 33) {
            Agua.programarSiguiente(this)
            return
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Agua.programarSiguiente(this)
            return
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("Activa los recordatorios")
            .setMessage("Agua puede enviarte avisos cada cierto tiempo para recordarte hidratarte. ¿Quieres permitir las notificaciones?")
            .setPositiveButton("Continuar") { _, _ ->
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
            .setNegativeButton("Ahora no", null)
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 &&
            grantResults.isNotEmpty() &&
            grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Agua.programarSiguiente(this)
            Toast.makeText(this, "Recordatorios activados 💧", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::countText.isInitialized) refrescar()
    }

    private fun statCard(icon: String, title: String, value: String, accent: Int): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(14), dp(12), dp(12))
            background = solid(panel, 19)
            addView(label(icon, 17, accent, true))
            val valueView = label(value, 24, white, true).apply { setPadding(0, dp(5), 0, 0) }
            if (title == "Vasos") vasosStatText = valueView else remainingStatText = valueView
            addView(valueView)
            addView(label(title, 12, muted, false))
        }

    private fun refrescar() {
        val vasos = Agua.vasos(this)
        val meta = Agua.META
        countText.text = "$vasos / $meta"
        litersText.text = "${Agua.litros(vasos)} registrados hoy"
        progress.progress = vasos.coerceAtMost(meta)
        statusText.text = when {
            vasos >= meta -> "¡Meta completada! Excelente constancia."
            vasos == 0 -> "¡Empieza con tu primer vaso!"
            else -> "Te faltan ${meta - vasos} vasos para tu meta."
        }
        vasosStatText.text = vasos.toString()
        remainingStatText.text = (meta - vasos).coerceAtLeast(0).toString()

        historyBox.removeAllViews()
        val entries = Agua.historial(this).take(7)
        if (entries.isEmpty()) {
            historyBox.addView(label("Todavía no hay registros.\nTu actividad aparecerá aquí.", 14, muted, false).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(20), 0, dp(20))
            })
        } else {
            entries.forEachIndexed { index, item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(14), 0, dp(14))
                }
                val day = label(if (item.first == Agua.hoy()) "Hoy" else item.first, 14, white, true)
                val amount = label("${item.second} vasos  ·  ${Agua.litros(item.second)}", 12, muted, false).apply {
                    gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
                }
                row.addView(day, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(amount)
                historyBox.addView(row)
                if (index != entries.lastIndex) {
                    historyBox.addView(View(this).apply { setBackgroundColor(Color.rgb(54, 48, 76)) },
                        params(LinearLayout.LayoutParams.MATCH_PARENT, dp(1)))
                }
            }
        }
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun solid(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun gradient(start: Int, end: Int, radius: Int): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(start, end)).apply {
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun params(width: Int, height: Int) = LinearLayout.LayoutParams(width, height)
}

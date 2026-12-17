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

    private val ink = Color.rgb(20, 48, 65)
    private val muted = Color.rgb(112, 137, 150)
    private val blue = Color.rgb(29, 139, 190)
    private val pale = Color.rgb(232, 247, 252)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(242, 250, 253)
        window.navigationBarColor = Color.rgb(242, 250, 253)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        Agua.canal(this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(30))
            background = solid(Color.rgb(242, 250, 253), 0)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(242, 250, 253))
            addView(page)
        }

        page.addView(label("HÁBITO DIARIO", 11, blue, true).apply {
            letterSpacing = 0.16f
            setPadding(0, dp(8), 0, dp(5))
        })
        page.addView(label("Hidrátate mejor", 29, ink, true))
        page.addView(label("Un vaso a la vez. Tu progreso cuenta.", 14, muted, false).apply {
            setPadding(0, dp(5), 0, dp(22))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = solid(Color.WHITE, 24)
            elevation = dp(3).toFloat()
        }
        page.addView(card, params(LinearLayout.LayoutParams.MATCH_PARENT, -2))

        card.addView(label("TU PROGRESO DE HOY", 12, muted, true))
        countText = label("0 / 8", 38, ink, true).apply { setPadding(0, dp(12), 0, 0) }
        card.addView(countText)
        litersText = label("0.00 L registrados", 14, muted, false).apply { setPadding(0, dp(2), 0, dp(18)) }
        card.addView(litersText)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = Agua.META
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(blue)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(pale)
        }
        card.addView(progress, params(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)))
        statusText = label("¡Vamos! Registra tu primer vaso.", 13, muted, false).apply {
            setPadding(0, dp(14), 0, dp(2))
        }
        card.addView(statusText)

        val add = Button(this).apply {
            text = "＋  Registrar un vaso"
            textSize = 16f
            isAllCaps = false
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = solid(blue, 18)
            elevation = dp(2).toFloat()
            setOnClickListener {
                Agua.agregarVaso(this@MainActivity)
                refrescar()
            }
        }
        val buttonWrap = LinearLayout(this).apply {
            setPadding(0, dp(18), 0, dp(24))
            addView(add, params(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)))
        }
        page.addView(buttonWrap)

        page.addView(label("Tu historial", 20, ink, true))
        page.addView(label("Tu registro de los últimos días", 13, muted, false).apply {
            setPadding(0, dp(4), 0, dp(12))
        })
        historyBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(4), dp(16), dp(4))
            background = solid(Color.WHITE, 20)
        }
        page.addView(historyBox, params(LinearLayout.LayoutParams.MATCH_PARENT, -2))
        page.addView(label("Un vaso estándar equivale a 250 ml.", 12, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, 0)
        })

        setContentView(scroll)
        refrescar()
    }

    override fun onResume() {
        super.onResume()
        if (::countText.isInitialized) refrescar()
    }

    private fun refrescar() {
        val vasos = Agua.vasos(this)
        val meta = Agua.META
        countText.text = "$vasos / $meta"
        litersText.text = "${Agua.litros(vasos)} registrados hoy"
        progress.progress = vasos.coerceAtMost(meta)
        statusText.text = when {
            vasos >= meta -> "¡Meta completada! Excelente constancia."
            vasos == 0 -> "¡Vamos! Registra tu primer vaso."
            else -> "Te faltan ${meta - vasos} vasos para completar tu meta."
        }

        historyBox.removeAllViews()
        val entries = Agua.historial(this).take(7)
        if (entries.isEmpty()) {
            historyBox.addView(label("Aún no hay registros.\n¡Tu primer vaso aparecerá aquí!", 14, muted, false).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(20), 0, dp(20))
            })
        } else {
            entries.forEachIndexed { index, item ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(13), 0, dp(13))
                }
                val day = label(if (item.first == Agua.hoy()) "Hoy" else item.first, 14, ink, true)
                val amount = label("${item.second} vasos · ${Agua.litros(item.second)}", 13, muted, false).apply {
                    gravity = Gravity.RIGHT or Gravity.CENTER_VERTICAL
                }
                row.addView(day, LinearLayout.LayoutParams(0, -2, 1f))
                row.addView(amount)
                historyBox.addView(row)
                if (index != entries.lastIndex) {
                    historyBox.addView(View(this).apply { setBackgroundColor(Color.rgb(237, 244, 247)) },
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
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun params(width: Int, height: Int) =
        LinearLayout.LayoutParams(width, height)
}

package com.example.agua

import android.Manifest
import android.app.Activity
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private lateinit var hoyTxt: TextView
    private lateinit var histTxt: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        Agua.canal(this)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 96, 48, 48)
        }
        val titulo = TextView(this).apply { text = "💧 Agua de hoy"; textSize = 24f }
        hoyTxt = TextView(this).apply { textSize = 34f; setTypeface(null, Typeface.BOLD); setPadding(0, 48, 0, 48) }
        val boton = Button(this).apply {
            text = "Ya tomé agua 💧"
            textSize = 20f
            setOnClickListener { Agua.agregarVaso(this@MainActivity); refrescar() }
        }
        histTxt = TextView(this).apply { textSize = 16f; setPadding(0, 64, 0, 0) }
        col.addView(titulo); col.addView(hoyTxt); col.addView(boton); col.addView(histTxt)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    override fun onResume() { super.onResume(); refrescar() }

    private fun refrescar() {
        val v = Agua.vasos(this)
        hoyTxt.text = "$v / ${Agua.META} vasos\n${Agua.litros(v)}"
        histTxt.text = "Historial por día\n\n" + Agua.historial(this)
            .joinToString("\n") { "${it.first}:  ${it.second} vasos · ${Agua.litros(it.second)}" }
    }
}

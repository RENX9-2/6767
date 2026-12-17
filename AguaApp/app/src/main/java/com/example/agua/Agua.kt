package com.example.agua

import android.app.*
import android.content.*
import java.text.SimpleDateFormat
import java.util.*

object Agua {
    const val CH = "agua"
    const val ML = 250
    const val META = 8
    const val CADA_HORAS = 2
    const val INSISTIR_MIN = 10
    const val DESDE = 8
    const val HASTA = 22

    fun prefs(c: Context) = c.getSharedPreferences("agua", Context.MODE_PRIVATE)
    fun hoy(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun vasos(c: Context, dia: String = hoy()) = prefs(c).getInt("g_$dia", 0)

    fun agregarVaso(c: Context) {
        prefs(c).edit().putInt("g_${hoy()}", vasos(c) + 1).putBoolean("pendiente", false).apply()
        alarma(c, "FOLLOWUP").let { (c.getSystemService(AlarmManager::class.java)).cancel(it) }
        c.getSystemService(NotificationManager::class.java).cancel(1)
        programarSiguiente(c)
    }

    fun historial(c: Context): List<Pair<String, Int>> =
        prefs(c).all.filterKeys { it.startsWith("g_") }
            .map { it.key.removePrefix("g_") to (it.value as Int) }
            .sortedByDescending { it.first }

    fun litros(v: Int) = String.format(Locale.getDefault(), "%.2f L", v * ML / 1000.0)

    private fun alarma(c: Context, accion: String): PendingIntent =
        PendingIntent.getBroadcast(
            c, accion.hashCode(),
            Intent(c, ReminderReceiver::class.java).setAction(accion),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun programar(c: Context, accion: String, en: Long) {
        c.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, en, alarma(c, accion))
    }

    fun programarSiguiente(c: Context) {
        val cal = Calendar.getInstance().apply { timeInMillis += CADA_HORAS * 3600_000L }
        val h = cal.get(Calendar.HOUR_OF_DAY)
        if (h >= HASTA) cal.add(Calendar.DAY_OF_YEAR, 1)
        if (h >= HASTA || h < DESDE) {
            cal.set(Calendar.HOUR_OF_DAY, DESDE); cal.set(Calendar.MINUTE, 0)
        }
        cal.set(Calendar.SECOND, 0)
        programar(c, "REMIND", cal.timeInMillis)
    }

    fun canal(c: Context) {
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CH, "Recordatorios de agua", NotificationManager.IMPORTANCE_HIGH)
        )
    }

    fun avisar(c: Context, texto: String) {
        canal(c)
        val abrir = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = Notification.Builder(c, CH)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("💧 Agua")
            .setContentText(texto)
            .setContentIntent(abrir)
            .setAutoCancel(true)
            .addAction(Notification.Action.Builder(null, "Ya tomé agua", alarma(c, "DRINK")).build())
            .build()
        c.getSystemService(NotificationManager::class.java).notify(1, n)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (i.action) {
            "REMIND" -> {
                Agua.prefs(c).edit().putBoolean("pendiente", true).apply()
                Agua.avisar(c, "Ya es hora de tomar agua")
                Agua.programar(c, "FOLLOWUP", System.currentTimeMillis() + Agua.INSISTIR_MIN * 60_000L)
                Agua.programarSiguiente(c)
            }
            "FOLLOWUP" -> if (Agua.prefs(c).getBoolean("pendiente", false))
                Agua.avisar(c, "Recuerda tomar agua, aún no lo has registrado")
            "DRINK" -> Agua.agregarVaso(c)
            Intent.ACTION_BOOT_COMPLETED -> Agua.programarSiguiente(c)
        }
    }
}

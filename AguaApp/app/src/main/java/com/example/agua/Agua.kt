package com.example.agua

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.*

object Agua {
    const val CH="agua"
    const val ML=250
    fun prefs(c:Context)=c.getSharedPreferences("agua",Context.MODE_PRIVATE)
    fun hoy():String=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())
    fun meta(c:Context)=prefs(c).getInt("goal",8)
    fun vasos(c:Context,dia:String=hoy())=prefs(c).getInt("g_"+dia,0)
    fun agregarVaso(c:Context)=agregarMl(c,ML)
    fun agregarMl(c:Context,ml:Int) {
        val p=prefs(c); val totalMl=p.getInt("ml_"+hoy(),vasos(c)*ML)+ml\n        p.edit().putInt("g_"+hoy(),totalMl/ML).putInt("ml_"+hoy(),totalMl).putBoolean("pendiente",false).apply()
        val alarm=c.getSystemService(AlarmManager::class.java)
        alarm.cancel(pending(c,"FOLLOWUP"))
        c.getSystemService(NotificationManager::class.java).cancel(1)
        programarSiguiente(c)
        actualizarWidget(c)
    }
    fun setVasos(c:Context,dia:String,v:Int) {
        prefs(c).edit().putInt("g_"+dia,v).putInt("ml_"+dia,v*ML).apply()
        actualizarWidget(c)
    }
    fun historial(c:Context):List<Pair<String,Int>> =
        prefs(c).all.filterKeys { it.startsWith("g_") }.map { it.key.removePrefix("g_") to (it.value as Int) }.sortedByDescending { it.first }
    fun litros(v:Int)=String.format(Locale.getDefault(),"%.2f L",v*ML/1000.0)
    fun racha(c:Context):Int {
        val cal=Calendar.getInstance(); var streak=0
        while(true) {
            val day=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.time)
            if(vasos(c,day)>=meta(c)) { streak++; cal.add(Calendar.DAY_OF_YEAR,-1) } else break
        }
        return streak
    }
    private fun pending(c:Context,action:String)=PendingIntent.getBroadcast(c,action.hashCode(),Intent(c,ReminderReceiver::class.java).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun programar(c:Context,action:String,at:Long) { c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pending(c,action)) }
    fun programarSiguiente(c:Context) {
        val p=prefs(c); val interval=p.getInt("interval",2).coerceIn(1,12); val start=p.getInt("start",8).coerceIn(0,22); val end=p.getInt("end",22).coerceIn(start+1,23)
        val cal=Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY,interval); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }
        if(cal.get(Calendar.HOUR_OF_DAY)>=end) { cal.add(Calendar.DAY_OF_YEAR,1); cal.set(Calendar.HOUR_OF_DAY,start) }
        if(cal.get(Calendar.HOUR_OF_DAY)<start) cal.set(Calendar.HOUR_OF_DAY,start)
        if(p.getBoolean("weekendPause",false) && cal.get(Calendar.DAY_OF_WEEK) in listOf(Calendar.SATURDAY,Calendar.SUNDAY)) {
            cal.add(Calendar.DAY_OF_YEAR, if(cal.get(Calendar.DAY_OF_WEEK)==Calendar.SATURDAY) 2 else 1); cal.set(Calendar.HOUR_OF_DAY,start)
        }
        programar(c,"REMIND",cal.timeInMillis)
    }
    fun canal(c:Context) {
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CH,"Recordatorios de agua",NotificationManager.IMPORTANCE_DEFAULT))
    }
    fun avisar(c:Context,texto:String) {
        if(android.os.Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) return
        canal(c)
        val open=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val drink=PendingIntent.getBroadcast(c,77,Intent(c,ReminderReceiver::class.java).setAction("DRINK"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n=Notification.Builder(c,CH).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("💧 Agua").setContentText(texto).setContentIntent(open).setAutoCancel(true)
            .addAction(Notification.Action.Builder(null,"Ya tomé agua",drink).build()).build()
        c.getSystemService(NotificationManager::class.java).notify(1,n)
    }
    fun actualizarWidget(c:Context) {
        val manager=AppWidgetManager.getInstance(c)
        val ids=manager.getAppWidgetIds(ComponentName(c,AguaWidget::class.java))
        if(ids.isNotEmpty()) AguaWidget.actualizar(c,manager,ids)
    }
}

class ReminderReceiver:BroadcastReceiver() {
    override fun onReceive(c:Context,i:Intent) {
        when(i.action) {
            "REMIND" -> { Agua.prefs(c).edit().putBoolean("pendiente",true).apply(); Agua.avisar(c,"Es hora de tomar un poco de agua."); Agua.programar(c,"FOLLOWUP",System.currentTimeMillis()+10*60_000L); Agua.programarSiguiente(c) }
            "FOLLOWUP" -> if(Agua.prefs(c).getBoolean("pendiente",false)) Agua.avisar(c,"Recuerda hidratarte cuando puedas.")
            "DRINK" -> Agua.agregarVaso(c)
            Intent.ACTION_BOOT_COMPLETED -> Agua.programarSiguiente(c)
        }
    }
}

class AguaWidget:android.appwidget.AppWidgetProvider() {
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray)=actualizar(c,m,ids)
    companion object {
        fun actualizar(c:Context,m:AppWidgetManager,ids:IntArray) {
            ids.forEach { id ->
                val v=RemoteViews(c.packageName,R.layout.widget_agua)
                val n=Agua.vasos(c); val goal=Agua.meta(c)
                v.setTextViewText(R.id.widget_count,n.toString()+" / "+goal+" vasos")
                v.setProgressBar(R.id.widget_progress,goal,n.coerceAtMost(goal),false)
                val intent=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                v.setOnClickPendingIntent(R.id.widget_root,intent)
                m.updateAppWidget(id,v)
            }
        }
    }
}

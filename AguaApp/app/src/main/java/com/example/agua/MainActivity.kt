package com.example.agua

import android.Manifest
import android.app.*
import android.appwidget.AppWidgetManager
import android.content.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    private lateinit var page: LinearLayout
    private lateinit var countText: TextView
    private lateinit var litersText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var statusText: TextView
    private lateinit var historyBox: LinearLayout
    private lateinit var vasosStatText: TextView
    private lateinit var remainingStatText: TextView
    private var theme = 0
    private val bg get() = if (theme == 1) Color.rgb(245,248,252) else Color.rgb(14,11,29)
    private val panel get() = if (theme == 1) Color.WHITE else Color.rgb(29,25,49)
    private val fg get() = if (theme == 1) Color.rgb(25,34,48) else Color.rgb(247,245,255)
    private val muted get() = if (theme == 1) Color.rgb(100,115,130) else Color.rgb(166,158,190)
    private val aqua get() = when(theme) { 1 -> Color.rgb(0,155,151); 2 -> Color.rgb(113,190,255); else -> Color.rgb(91,222,218) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        theme = Agua.prefs(this).getInt("theme",0)
        Agua.canal(this)
        construir()
        window.decorView.post { solicitarPermisoNotificaciones() }
    }

    private fun construir() {
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = if(theme==1) View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0
        page = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(22),dp(20),dp(30)); setBackgroundColor(bg) }
        val scroll=ScrollView(this).apply { isFillViewport=true; setBackgroundColor(bg); addView(page) }
        val header=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        header.addView(label("◉  AQUA",15,aqua,true),LinearLayout.LayoutParams(0,-2,1f))
        header.addView(action("⚙", "Ajustes") { ajustes() })
        page.addView(header)
        page.addView(label("Cuida tu\nhidratación.",30,fg,true).apply { setPadding(0,dp(20),0,dp(6)) })
        page.addView(label("Pequeños hábitos, grandes cambios.",14,muted,false).apply { setPadding(0,0,0,dp(20)) })

        val hero=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),dp(20),dp(20),dp(20)); background=gradient(Color.rgb(107,45,190),Color.rgb(37,34,91),25); elevation=dp(4).toFloat() }
        page.addView(hero,params(-1,-2))
        hero.addView(label("PROGRESO DE HOY",11,Color.rgb(225,211,255),true))
        countText=label("0 / 8",40,Color.WHITE,true).apply { setPadding(0,dp(8),0,0) }; hero.addView(countText)
        litersText=label("0.00 L registrados",14,Color.rgb(225,215,246),false).apply { setPadding(0,0,0,dp(16)) }; hero.addView(litersText)
        progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=Agua.meta(this@MainActivity); progressTintList=android.content.res.ColorStateList.valueOf(aqua); progressBackgroundTintList=android.content.res.ColorStateList.valueOf(Color.rgb(75,66,119)) }
        hero.addView(progress,params(-1,dp(9)))
        statusText=label("¡Empieza con tu primer vaso!",13,Color.WHITE,false).apply { setPadding(0,dp(12),0,0) }; hero.addView(statusText)

        val add=Button(this).apply { text="＋  Registrar agua"; textSize=16f; isAllCaps=false; setTextColor(Color.rgb(12,37,47)); typeface=Typeface.DEFAULT_BOLD; background=gradient(Color.rgb(104,235,218),Color.rgb(66,190,203),18); setOnClickListener { elegirCantidad() } }
        page.addView(add,params(-1,dp(54))); (add.layoutParams as LinearLayout.LayoutParams).topMargin=dp(16); (add.layoutParams as LinearLayout.LayoutParams).bottomMargin=dp(20)

        page.addView(label("Resumen de hoy",19,fg,true))
        val stats=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setPadding(0,dp(10),0,0) }
        val s1=statCard("💧","Vasos","0"); val s2=statCard("◷","Restantes","8")
        stats.addView(s1,LinearLayout.LayoutParams(0,dp(100),1f).apply { marginEnd=dp(6) }); stats.addView(s2,LinearLayout.LayoutParams(0,dp(100),1f).apply { marginStart=dp(6) }); page.addView(stats)

        page.addView(label("Tu semana",19,fg,true).apply { setPadding(0,dp(23),0,dp(10)) })
        page.addView(graficaSemanal(),params(-1,dp(126)))
        val shortcuts=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; setPadding(0,dp(14),0,0) }
        shortcuts.addView(action("▦  Calendario","Calendario") { calendario() },LinearLayout.LayoutParams(0,dp(44),1f))
        shortcuts.addView(action("✦  Logros","Logros") { logros() },LinearLayout.LayoutParams(0,dp(44),1f))
        page.addView(shortcuts)

        page.addView(label("Historial",19,fg,true).apply { setPadding(0,dp(24),0,dp(10)) })
        historyBox=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(15),dp(4),dp(15),dp(4)); background=solid(panel,18) }
        page.addView(historyBox,params(-1,-2))
        page.addView(label("Mantén pulsado un día para editarlo o eliminarlo.",11,muted,false).apply { setPadding(0,dp(8),0,0) })
        setContentView(scroll)
        refrescar()
    }

    private fun refrescar() {
        val n=Agua.vasos(this); val goal=Agua.meta(this)
        countText.text=n.toString()+" / "+goal
        litersText.text=Agua.litros(n)+" registrados hoy"
        progress.max=goal; progress.progress=n.coerceAtMost(goal)
        statusText.text=if(n>=goal) "¡Objetivo alcanzado! Excelente constancia." else "Te faltan "+(goal-n).coerceAtLeast(0)+" vasos para tu meta."
        vasosStatText.text=n.toString(); remainingStatText.text=(goal-n).coerceAtLeast(0).toString()
        historyBox.removeAllViews()
        val entries=Agua.historial(this).take(14)
        if(entries.isEmpty()) historyBox.addView(label("Todavía no hay registros.",14,muted,false).apply { gravity=Gravity.CENTER; setPadding(0,dp(18),0,dp(18)) })
        entries.forEach { item ->
            val row=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL; setPadding(0,dp(12),0,dp(12)) }
            row.addView(label(if(item.first==Agua.hoy()) "Hoy" else item.first,14,fg,true),LinearLayout.LayoutParams(0,-2,1f))
            row.addView(label(item.second.toString()+" vasos · "+Agua.litros(item.second),12,muted,false))
            row.setOnLongClickListener { editarDia(item.first,item.second); true }
            historyBox.addView(row)
            historyBox.addView(View(this).apply { setBackgroundColor(if(theme==1) Color.rgb(230,235,240) else Color.rgb(54,48,76)) },params(-1,dp(1)))
        }
        actualizarWidget()
    }

    private fun elegirCantidad() {
        val opciones=arrayOf("150 ml","250 ml","350 ml","500 ml","Cantidad personalizada")
        AlertDialog.Builder(this).setTitle("¿Cuánta agua tomaste?").setItems(opciones) { _,which ->
            if(which<4) registrar(intArrayOf(150,250,350,500)[which]) else {
                val input=EditText(this).apply { inputType=2; hint="Mililitros" }
                AlertDialog.Builder(this).setTitle("Cantidad en ml").setView(input).setPositiveButton("Registrar") { _,_-> val ml=input.text.toString().toIntOrNull(); if(ml!=null && ml in 1..3000) registrar(ml) else aviso("Introduce entre 1 y 3000 ml.") }.setNegativeButton("Cancelar",null).show()
            }
        }.setNegativeButton("Cancelar",null).show()
    }
    private fun registrar(ml:Int) { Agua.agregarMl(this,ml); refrescar(); Toast.makeText(this,"+"+ml+" ml registrados",Toast.LENGTH_SHORT).show() }

    private fun graficaSemanal(): View {
        val box=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.BOTTOM; setPadding(dp(10),dp(8),dp(10),dp(8)); background=solid(panel,18) }
        val cal=Calendar.getInstance()
        val values=(6 downTo 0).map { ago -> cal.time=Date(); cal.add(Calendar.DAY_OF_YEAR,-ago); Agua.vasos(this,SimpleDateFormat("yyyy-MM-dd",Locale.US).format(cal.time)) }
        val days=arrayOf("L","M","X","J","V","S","D")
        values.forEachIndexed { i,v ->
            val col=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; gravity=Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL }
            col.addView(label(v.toString(),10,muted,true).apply { gravity=Gravity.CENTER })
            val bar=View(this).apply { background=solid(aqua,8) }
            col.addView(bar,LinearLayout.LayoutParams(dp(17),dp((v.coerceAtLeast(1)*7).coerceAtMost(70))).apply { topMargin=dp(5) })
            col.addView(label(days[i],10,muted,false).apply { gravity=Gravity.CENTER; setPadding(0,dp(5),0,0) })
            box.addView(col,LinearLayout.LayoutParams(0,-1,1f))
        }
        return box
    }

    private fun calendario() {
        val rows=Agua.historial(this).sortedByDescending { it.first }.joinToString("\n") { it.first+"   ·   "+it.second+" vasos" }
        AlertDialog.Builder(this).setTitle("Calendario de actividad").setMessage(if(rows.isBlank()) "Todavía no hay días registrados." else rows).setPositiveButton("Cerrar",null).show()
    }
    private fun logros() {
        val total=Agua.historial(this).sumOf { it.second }
        val streak=Agua.racha(this)
        val msg=listOf("💧 Primer vaso  "+if(total>=1) "✓" else "—","🌊 10 vasos acumulados  "+if(total>=10) "✓" else "—","🏅 50 vasos acumulados  "+if(total>=50) "✓" else "—","🔥 Racha de 3 días  "+if(streak>=3) "✓" else "—","⭐ Racha de 7 días  "+if(streak>=7) "✓" else "—").joinToString("\n\n")
        AlertDialog.Builder(this).setTitle("Tus logros").setMessage(msg).setPositiveButton("Genial",null).show()
    }
    private fun editarDia(day:String,current:Int) {
        val input=EditText(this).apply { inputType=2; setText(current.toString()) }
        AlertDialog.Builder(this).setTitle("Editar "+day).setMessage("Cantidad de vasos (0 para borrar)").setView(input)
            .setPositiveButton("Guardar") { _,_-> val v=input.text.toString().toIntOrNull(); if(v!=null && v in 0..100) { Agua.setVasos(this,day,v); refrescar() } }
            .setNeutralButton("Eliminar") { _,_-> Agua.setVasos(this,day,0); refrescar() }.setNegativeButton("Cancelar",null).show()
    }

    private fun ajustes() {
        val items=arrayOf("Recordatorios","Meta diaria","Tema visual","Exportar copia de seguridad","Importar copia de seguridad","Actualizar widget")
        AlertDialog.Builder(this).setTitle("Ajustes").setItems(items) { _,i -> when(i) { 0->ajustesRecordatorios(); 1->editarMeta(); 2->cambiarTema(); 3->exportar(); 4->importar(); 5->actualizarWidget() } }.show()
    }
    private fun ajustesRecordatorios() {
        val prefs=Agua.prefs(this)
        val input=EditText(this).apply { inputType=2; hint="Intervalo en horas"; setText(prefs.getInt("interval",2).toString()) }
        val start=EditText(this).apply { inputType=2; hint="Hora inicio (0-23)"; setText(prefs.getInt("start",8).toString()) }
        val end=EditText(this).apply { inputType=2; hint="Hora fin (1-23)"; setText(prefs.getInt("end",22).toString()) }
        val silent=CheckBox(this).apply { text="Pausar los fines de semana"; isChecked=prefs.getBoolean("weekendPause",false) }
        val layout=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(20),0,dp(20),0); addView(label("Cada cuántas horas",13,fg,false)); addView(input); addView(label("Desde qué hora",13,fg,false)); addView(start); addView(label("Hasta qué hora",13,fg,false)); addView(end); addView(silent) }
        AlertDialog.Builder(this).setTitle("Recordatorios").setView(layout).setPositiveButton("Guardar") { _,_-> 
            val interval=input.text.toString().toIntOrNull() ?: 2; val a=start.text.toString().toIntOrNull() ?: 8; val b=end.text.toString().toIntOrNull() ?: 22
            if(interval in 1..12 && a in 0..22 && b in 1..23 && b>a) { prefs.edit().putInt("interval",interval).putInt("start",a).putInt("end",b).putBoolean("weekendPause",silent.isChecked).apply(); Agua.programarSiguiente(this); aviso("Preferencias guardadas.") } else aviso("Revisa las horas y el intervalo.")
        }.setNegativeButton("Cancelar",null).show()
    }
    private fun editarMeta() {
        val input=EditText(this).apply { inputType=2; setText(Agua.meta(this@MainActivity).toString()) }
        AlertDialog.Builder(this).setTitle("Meta diaria").setMessage("Objetivo en vasos").setView(input).setPositiveButton("Guardar") { _,_-> val v=input.text.toString().toIntOrNull(); if(v!=null && v in 1..30) { Agua.prefs(this).edit().putInt("goal",v).apply(); refrescar() } }.setNegativeButton("Cancelar",null).show()
    }
    private fun cambiarTema() {
        val themes=arrayOf("Morado + turquesa","Claro","Azul noche")
        AlertDialog.Builder(this).setTitle("Tema").setSingleChoiceItems(themes,theme) { d,which -> theme=which; Agua.prefs(this).edit().putInt("theme",which).apply(); d.dismiss(); construir() }.setNegativeButton("Cancelar",null).show()
    }

    private val CREATE_BACKUP=41
    private val OPEN_BACKUP=42
    private fun exportar() { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/json").putExtra(Intent.EXTRA_TITLE,"agua-backup.json"),CREATE_BACKUP) }
    private fun importar() { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),OPEN_BACKUP) }
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(resultCode!=RESULT_OK || data?.data==null) return
        try {
            if(requestCode==CREATE_BACKUP) {
                val obj=JSONObject(); Agua.prefs(this).all.forEach { (k,v)-> obj.put(k,v) }
                contentResolver.openOutputStream(data.data!!)?.bufferedWriter()?.use { it.write(obj.toString(2)) }
                aviso("Copia exportada.")
            } else if(requestCode==OPEN_BACKUP) {
                val raw=contentResolver.openInputStream(data.data!!)?.bufferedReader()?.use { it.readText() } ?: ""
                val obj=JSONObject(raw); val edit=Agua.prefs(this).edit()
                obj.keys().forEach { k-> val v=obj.get(k); when(v) { is Int->edit.putInt(k,v); is Boolean->edit.putBoolean(k,v); is String->edit.putString(k,v); is Long->edit.putLong(k,v) } }
                edit.apply(); theme=Agua.prefs(this).getInt("theme",0); construir(); aviso("Copia restaurada.")
            }
        } catch(e:Exception) { aviso("No se pudo procesar el archivo.") }
    }

    private fun solicitarPermisoNotificaciones() {
        if(Build.VERSION.SDK_INT<33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==android.content.pm.PackageManager.PERMISSION_GRANTED) { Agua.programarSiguiente(this); return }
        AlertDialog.Builder(this).setTitle("Activa los recordatorios").setMessage("Agua puede enviarte avisos para recordarte hidratarte. ¿Quieres permitir las notificaciones?")
            .setPositiveButton("Continuar") { _,_-> requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),100) }.setNegativeButton("Ahora no",null).show()
    }
    override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if(requestCode==100 && grantResults.isNotEmpty() && grantResults[0]==android.content.pm.PackageManager.PERMISSION_GRANTED) { Agua.programarSiguiente(this); aviso("Recordatorios activados 💧") }
    }
    private fun actualizarWidget() {
        val ids=AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this,AguaWidget::class.java))
        val intent=Intent(this,AguaWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids)
        sendBroadcast(intent); aviso("Widget actualizado.")
    }
    private fun action(text:String,desc:String,onClick:()->Unit)=Button(this).apply { this.text=text; textSize=12f; isAllCaps=false; setTextColor(fg); background=solid(panel,14); contentDescription=desc; setOnClickListener { onClick() } }
    private fun statCard(icon:String,title:String,value:String)=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(14),dp(12),dp(10),dp(10)); background=solid(panel,17); addView(label(icon,17,aqua,true)); val t=label(value,23,fg,true); if(title=="Vasos") vasosStatText=t else remainingStatText=t; addView(t); addView(label(title,12,muted,false)) }
    private fun label(s:String,size:Int,color:Int,bold:Boolean)=TextView(this).apply { text=s; textSize=size.toFloat(); setTextColor(color); if(bold) typeface=Typeface.DEFAULT_BOLD }
    private fun aviso(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    private fun solid(c:Int,r:Int)=GradientDrawable().apply { setColor(c); cornerRadius=dp(r).toFloat() }
    private fun gradient(a:Int,b:Int,r:Int)=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(a,b)).apply { cornerRadius=dp(r).toFloat() }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun params(w:Int,h:Int)=LinearLayout.LayoutParams(w,h)
}

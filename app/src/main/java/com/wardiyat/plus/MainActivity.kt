
package com.wardiyat.plus
import android.Manifest, android.app.*, android.content.*, android.content.pm.PackageManager, android.media.MediaPlayer, android.net.Uri, android.os.*, android.provider.OpenableColumns, android.widget.*
import androidx.activity.result.contract.ActivityResultContracts, androidx.appcompat.app.AppCompatActivity, androidx.core.app.ActivityCompat, androidx.core.content.ContextCompat
import org.json.JSONArray
import java.io.File, java.util.*
class MainActivity: AppCompatActivity(){
 data class Theme(val id:Int,val name:String,val bg:String,val accent:String,val text:String)
 var themes=listOf<Theme>(); var current=1; var player:MediaPlayer?=null
 var pickAudio=registerForActivityResult(ActivityResultContracts.GetContent()){ uri:Uri? -> uri?.let{ copyToInternal(it); save("adhan_uri", it.toString()); toast("تم اختيار صوت الأذان"); updateLabels() } }
 var pickFile=registerForActivityResult(ActivityResultContracts.GetContent()){ uri:Uri? -> uri?.let{ copyToInternal(it); save("adhan_uri", it.toString()); toast("تم اختيار ملف الأذان") } }
 override fun onCreate(s:Bundle?){ super.onCreate(s); setContentView(R.layout.activity_main)
  loadThemes(); current=getInt("theme",1); applyTheme(current)
  findViewById<Button>(R.id.btnThemes).setOnClickListener{ showThemes() }
  findViewById<Button>(R.id.btnPick).setOnClickListener{ pickAudio.launch("audio/*") }
  findViewById<Button>(R.id.btnPickFile).setOnClickListener{ pickFile.launch("*/*") }
  findViewById<Button>(R.id.btnTest).setOnClickListener{ playAdhan() }
  findViewById<Button>(R.id.btnStop).setOnClickListener{ player?.stop(); player?.release(); player=null }
  findViewById<Button>(R.id.btnSilent).setOnClickListener{ toggleSilent() }
  findViewById<Button>(R.id.btnCalc).setOnClickListener{ calcShift() }
  requestPerms(); updateLabels(); startClock() }
 fun loadThemes(){ val txt=assets.open("themes.json").bufferedReader().readText(); val arr=JSONArray(txt); val l=mutableListOf<Theme>(); for(i in 0 until arr.length()){ val o=arr.getJSONObject(i); l.add(Theme(o.getInt("id"),o.getString("name"),o.getString("bg"),o.getString("accent"),o.getString("text"))) }; themes=l }
 fun applyTheme(id:Int){ current=id; save("theme",id.toString()); val t=themes.first{it.id==id}; window.decorView.setBackgroundColor(android.graphics.Color.parseColor(t.bg)); findViewById<TextView>(R.id.title).setTextColor(android.graphics.Color.parseColor(t.text)); findViewById<TextView>(R.id.clock).setTextColor(android.graphics.Color.parseColor(t.accent)); findViewById<TextView>(R.id.status).setTextColor(android.graphics.Color.parseColor(t.text)) }
 fun showThemes(){ val names=themes.map{it.name}.toTypedArray(); AlertDialog.Builder(this).setTitle("اختر من 54 ثيم").setSingleChoiceItems(names,current-1){d, which-> applyTheme(which+1); d.dismiss()}.show() }
 fun copyToInternal(uri:Uri){ try{ contentResolver.openInputStream(uri)?.use{ input-> val name=getFileName(uri) ?: "adhan_${System.currentTimeMillis()}"; val out=File(filesDir, name); out.outputStream().use{ input.copyTo(it) }; save("adhan_file", out.absolutePath) } }catch(e:Exception){ toast("خطأ: ${e.message}") } }
 fun getFileName(uri:Uri):String?{ var n:String?=null; contentResolver.query(uri,null,null,null,null)?.use{ c-> if(c.moveToFirst()){ val idx=c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if(idx>=0) n=c.getString(idx) } }; return n }
 fun playAdhan(){ try{ player?.release(); val path=getStr("adhan_file",""); player=if(path.isNotEmpty() && File(path).exists()) MediaPlayer().apply{ setDataSource(path); prepare(); start() } else { val uri=getStr("adhan_uri",""); if(uri.isEmpty()){ toast("اختر صوت الأذان من ملفاتك أولاً"); return }; MediaPlayer.create(this, Uri.parse(uri))?.apply{ start() } }; toast("تشغيل الأذان") }catch(e:Exception){ toast("تعذر التشغيل: اختر ملف صوتي mp3") } }
 fun toggleSilent(){ val s=!getBool("silent"); save("silent",s.toString()); toast(if(s) "الوضع الصامت: شغال - كل الأصوات متوقفة" else "الوضع الصامت: متوقف") }
 fun calcShift(){ val start=findViewById<EditText>(R.id.start).text.toString(); val end=findViewById<EditText>(R.id.end).text.toString(); if(start.isEmpty()||end.isEmpty()){ toast("اكتب بداية ونهاية الوردية"); return }; try{ val f=java.text.SimpleDateFormat("HH:mm",Locale.getDefault()); val diff=(f.parse(end)!!.time - f.parse(start)!!.time)/60000; val h=if(diff<0) diff+1440 else diff; findViewById<TextView>(R.id.status).text="مدة الوردية: ${h/60} ساعة و ${h%60} دقيقة"; scheduleBreak() }catch(e:Exception){ toast("اكتب الوقت كده 08:00") } }
 fun scheduleBreak(){ val intent=Intent(this, AdhanReceiver::class.java); val pi=PendingIntent.getBroadcast(this,1,intent,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT); val am=getSystemService(ALARM_SERVICE) as AlarmManager; am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis()+30*60*1000, pi); toast("تم جدولة تنبيه البريك بعد 30 دقيقة") }
 fun startClock(){ val t=findViewById<TextView>(R.id.clock); val h=Handler(Looper.getMainLooper()); val r=object:Runnable{ override fun run(){ t.text=java.text.SimpleDateFormat("HH:mm:ss",Locale.getDefault()).format(Date()); h.postDelayed(this,1000) } }; h.post(r) }
 fun requestPerms(){ if(Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) }
 fun save(k:String,v:String){ getSharedPreferences("wardiyat",MODE_PRIVATE).edit().putString(k,v).apply() }
 fun getStr(k:String,d:String)=getSharedPreferences("wardiyat",MODE_PRIVATE).getString(k,d) ?: d
 fun getInt(k:String,d:Int)=getSharedPreferences("wardiyat",MODE_PRIVATE).getString(k,d.toString())?.toIntOrNull() ?: d
 fun getBool(k:String)=getSharedPreferences("wardiyat",MODE_PRIVATE).getString(k,"false")=="true"
 fun updateLabels(){ val f=getStr("adhan_file",""); findViewById<TextView>(R.id.adhanLabel).text=if(f.isNotEmpty()) "ملف الأذان: ${File(f).name}" else "لم يتم اختيار صوت أذان بعد - اختر من ملفاتك" }
 fun toast(m:String){ Toast.makeText(this,m,Toast.LENGTH_SHORT).show() }
}

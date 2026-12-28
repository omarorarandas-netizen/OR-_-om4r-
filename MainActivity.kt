package com.orom4r.downloader

import android.app.DatePickerDialog
import android.content.ContentValues
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.io.FileInputStream
import java.util.Calendar
import java.util.concurrent.Executors
import javax.script.ScriptEngineManager

class MainActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var url: EditText
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var download: Button
    private lateinit var type: Spinner
    private lateinit var quality: Spinner
    private lateinit var historyBox: TextView
    private var currentPage = "home"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Python.isStarted()) Python.start(AndroidPlatform(this))
        showHome()
        handleShareIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
        if (intent.action == Intent.ACTION_SEND) showDownloader()
    }

    private fun shell(title: String): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 18, 20, 18)
            setBackgroundColor(0xFF090711.toInt())
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val back = Button(this).apply {
            text = "‹"; textSize = 24f; isAllCaps = false
            setOnClickListener { showHome() }
        }
        top.addView(back, LinearLayout.LayoutParams(52, 48))
        top.addView(label(title, 20f, 0xFFFFFFFF.toInt(), true), LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(top)
        root.addView(space(12))
        return root
    }

    private fun showHome() {
        currentPage = "home"
        shell("OR_om4r")
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.or_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            layoutParams = LinearLayout.LayoutParams(128, 128).apply { gravity = Gravity.CENTER_HORIZONTAL }
        }
        root.addView(logo)
        root.addView(label("OR_om4r TOOLBOX", 23f, 0xFFFFFFFF.toInt(), true))
        root.addView(label("كل أدواتك في مكان واحد", 13f, 0xFFB9A5F7.toInt(), true))
        root.addView(space(22))
        sectionButton("قسم التحميل", "فيديوهات وصوت من المواقع المدعومة") { showDownloader() }
        sectionButton("الأدوات بدون إنترنت", "حاسبة رياضية • حساب العمر • الملاحظات") { showOfflineTools() }
        sectionButton("أقسام أخرى", "قريباً") { showComingSoon("أقسام أخرى") }
        root.addView(space(16))
        root.addView(label("الإصدار 3 • OR_om4r", 11f, 0xFF777080.toInt(), true))
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showOfflineTools() {
        currentPage = "tools"
        shell("الأدوات بدون إنترنت")
        sectionButton("آلة حاسبة رياضية", "عمليات حسابية عادية، بدون أدوات علوم") { showCalculator() }
        sectionButton("احسب عمرك", "العمر بالسنين والشهور والأيام") { showAgeCalculator() }
        sectionButton("الملاحظات", "اكتب واحفظ ملاحظاتك على الهاتف") { showNotes() }
        sectionButton("أدوات إضافية", "سيتم إضافتها لاحقاً") { showComingSoon("أدوات إضافية") }
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showDownloader() {
        currentPage = "download"
        shell("قسم التحميل")
        root.addView(label("OR_om4r DOWNLOADER", 22f, 0xFFFFFFFF.toInt(), true))
        root.addView(label("MULTI-SITE MEDIA DOWNLOADER", 10f, 0xFFB9A5F7.toInt(), true))
        root.addView(space(18))
        root.addView(label("رابط الفيديو أو الصوت", 14f, 0xFFFFFFFF.toInt(), false))
        url = EditText(this).apply {
            hint = "الصق الرابط هنا"
            setHintTextColor(0xFF8F899D.toInt()); setTextColor(0xFFFFFFFF.toInt())
            setSingleLine(true); setPadding(14, 10, 14, 10)
            setBackgroundColor(0xFF211B30.toInt()); textDirection = View.TEXT_DIRECTION_LTR
        }
        root.addView(url, LinearLayout.LayoutParams(-1, 54))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply {
            text = "لصق"; isAllCaps = false
            setOnClickListener {
                val clip = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                if (clip.hasPrimaryClip()) url.setText(clip.primaryClip?.getItemAt(0)?.coerceToText(this@MainActivity)?.toString().orEmpty())
            }
        }, LinearLayout.LayoutParams(0, 48, 1f))
        actions.addView(Button(this).apply { text = "مسح"; isAllCaps = false; setOnClickListener { url.text.clear() } },
            LinearLayout.LayoutParams(0, 48, 1f))
        root.addView(actions)
        root.addView(label("نوع الملف", 14f, 0xFFFFFFFF.toInt(), false))
        type = spinner(listOf("فيديو", "صوت (حسب صيغة المصدر)")); root.addView(type)
        root.addView(label("الجودة", 14f, 0xFFFFFFFF.toInt(), false))
        quality = spinner(listOf("أفضل جودة", "1080p", "720p", "480p")); root.addView(quality)
        download = Button(this).apply {
            text = "ابدأ التحميل"; isAllCaps = false; setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF7C3AED.toInt()); setOnClickListener { startDownload() }
        }
        root.addView(download, LinearLayout.LayoutParams(-1, 54))
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { visibility = View.GONE; isIndeterminate = true }
        root.addView(progress, LinearLayout.LayoutParams(-1, 8))
        status = label("يدعم المواقع التي يستطيع محرك yt-dlp استخراج روابطها. المواقع المحمية أو الخاصة قد لا تعمل.", 12f, 0xFFB8B2C6.toInt(), false)
        root.addView(status)
        root.addView(label("آخر التحميلات", 16f, 0xFFFFFFFF.toInt(), false))
        historyBox = label("", 12f, 0xFFB8B2C6.toInt(), false); root.addView(historyBox); refreshHistory()
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showCalculator() {
        currentPage = "calculator"
        shell("آلة حاسبة رياضية")
        val display = EditText(this).apply {
            hint = "0"; textSize = 28f; gravity = Gravity.END
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF8F899D.toInt())
            setSingleLine(true); setPadding(12, 18, 12, 18); setBackgroundColor(0xFF211B30.toInt())
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        root.addView(display, LinearLayout.LayoutParams(-1, 76))
        val keys = listOf("7","8","9","÷","4","5","6","×","1","2","3","−","0",".","⌫","+","C","%","=")
        for (row in keys.chunked(4)) {
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEach { key ->
                val b = Button(this).apply {
                    text = key; isAllCaps = false; textSize = 18f
                    setOnClickListener {
                        when(key) {
                            "C" -> display.text.clear()
                            "⌫" -> { val s=display.text.toString(); if(s.isNotEmpty()) display.setText(s.dropLast(1)) }
                            "=" -> {
                                val expression = display.text.toString().replace("×","*").replace("÷","/").replace("−","-")
                                try {
                                    val result = SimpleMath.eval(expression)
                                    display.setText(result)
                                } catch (_: Exception) { display.setText("خطأ") }
                            }
                            else -> { if(display.text.toString()=="خطأ") display.text.clear(); display.append(key) }
                        }
                    }
                }
                line.addView(b, LinearLayout.LayoutParams(0, 62, 1f))
            }
            root.addView(line)
        }
        root.addView(label("عمليات حسابية أساسية فقط، بدون معادلات أو أدوات علوم.", 12f, 0xFFB8B2C6.toInt(), false))
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showAgeCalculator() {
        currentPage = "age"
        shell("احسب عمرك")
        val chosen = Calendar.getInstance()
        val dateText = label("اختار تاريخ ميلادك", 17f, 0xFFFFFFFF.toInt(), true)
        root.addView(dateText)
        val result = label("", 15f, 0xFFB9A5F7.toInt(), true)
        root.addView(Button(this).apply {
            text = "اختيار تاريخ الميلاد"; isAllCaps = false
            setOnClickListener {
                DatePickerDialog(this@MainActivity, { _, y, m, d ->
                    chosen.set(y,m,d)
                    dateText.text = String.format("%02d/%02d/%04d", d,m+1,y)
                    val now=Calendar.getInstance()
                    if (chosen.after(now)) { result.text = "تاريخ الميلاد لا يمكن أن يكون في المستقبل."; return@DatePickerDialog }
                    var years=now.get(Calendar.YEAR)-y
                    var months=now.get(Calendar.MONTH)-m
                    var days=now.get(Calendar.DAY_OF_MONTH)-d
                    if(days<0) { months--; val prev=now.clone() as Calendar; prev.add(Calendar.MONTH,-1); days += prev.getActualMaximum(Calendar.DAY_OF_MONTH) }
                    if(months<0) { years--; months+=12 }
                    val totalDays=((now.timeInMillis-chosen.timeInMillis)/86400000L)
                    result.text="عمرك: $years سنة و$months شهر و$days يوم\\nإجمالي الأيام تقريباً: $totalDays يوم"
                }, 2000,0,1).show()
            }
        })
        root.addView(space(18)); root.addView(result)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun showNotes() {
        currentPage = "notes"
        shell("الملاحظات")
        val prefs=getSharedPreferences("or_notes",MODE_PRIVATE)
        val field=EditText(this).apply {
            hint="اكتب ملاحظتك هنا..."; setText(prefs.getString("text",""))
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF8F899D.toInt())
            gravity=Gravity.TOP or Gravity.START; minLines=12
            setPadding(14,14,14,14); setBackgroundColor(0xFF211B30.toInt())
        }
        root.addView(field,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(Button(this).apply {
            text="حفظ الملاحظات"; isAllCaps=false
            setOnClickListener { prefs.edit().putString("text",field.text.toString()).apply(); Toast.makeText(this@MainActivity,"تم حفظ الملاحظات على الهاتف",Toast.LENGTH_SHORT).show() }
        })
        root.addView(Button(this).apply {
            text="مسح الكل"; isAllCaps=false
            setOnClickListener { field.text.clear(); prefs.edit().remove("text").apply() }
        })
        setContentView(root)
    }

    private fun showComingSoon(name:String) {
        currentPage="later"
        shell(name)
        root.addView(label("القسم ده هيتضاف في تحديث لاحق.",16f,0xFFB9A5F7.toInt(),true))
        setContentView(root)
    }

    private fun sectionButton(title:String, subtitle:String, action:()->Unit) {
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL; setPadding(16,12,16,12)
            setBackgroundColor(0xFF211B30.toInt())
        }
        box.addView(label(title,18f,0xFFFFFFFF.toInt(),false))
        box.addView(label(subtitle,12f,0xFFB9A5F7.toInt(),false))
        box.setOnClickListener { action() }
        root.addView(box,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=12 })
    }

    private fun label(s:String,size:Float,color:Int,center:Boolean):TextView =
        TextView(this).apply { text=s; textSize=size; setTextColor(color); gravity=if(center) Gravity.CENTER else Gravity.START; setPadding(0,5,0,5) }
    private fun space(h:Int)=View(this).apply { layoutParams=LinearLayout.LayoutParams(1,h) }
    private fun spinner(items:List<String>)=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,items) }

    private fun startDownload() {
        val link=url.text.toString().trim()
        if(link.isEmpty()){status.text="الصق الرابط الأول.";return}
        download.isEnabled=false;progress.visibility=View.VISIBLE;status.text="جاري تحليل الرابط والتنزيل..."
        val kind=if(type.selectedItemPosition==1) "audio" else "video"
        val q=listOf("best","1080","720","480")[quality.selectedItemPosition]
        executor.execute {
            try {
                val out=File(getExternalFilesDir(null),"downloads").apply{mkdirs()}
                val result=Python.getInstance().getModule("downloader").callAttr("download_media",link,kind,q,out.absolutePath)
                if(result.get("ok").toBoolean()){
                    val file=File(result.get("path").toString()); val saved=copyToDownloads(file)
                    runOnUiThread { status.text=if(saved) "اكتمل التنزيل في Download/OR_om4r." else "تم التنزيل داخل ملفات التطبيق."; if(saved)addHistory(file.name) }
                }else{
                    val err=result.get("error").toString()
                    runOnUiThread { status.text="تعذر التحميل: $err" }
                }
            }catch(e:Exception){runOnUiThread{status.text="حصل خطأ: ${e.message ?: "غير معروف"}"}}
            finally{runOnUiThread{download.isEnabled=true;progress.visibility=View.GONE}}
        }
    }

    private fun handleShareIntent(i:Intent?) {
        if(i?.action==Intent.ACTION_SEND && i.type=="text/plain") {
            val shared=i.getStringExtra(Intent.EXTRA_TEXT)
            if(!shared.isNullOrBlank() && ::url.isInitialized) url.setText(shared.trim())
        }
    }
    private fun addHistory(title:String) {
        val p=getSharedPreferences("or_history",MODE_PRIVATE)
        val list=(listOf(title)+p.getString("items","").orEmpty().lines().filter{it.isNotBlank()}).distinct().take(12)
        p.edit().putString("items",list.joinToString("\\n")).apply();refreshHistory()
    }
    private fun refreshHistory(){if(::historyBox.isInitialized){val s=getSharedPreferences("or_history",MODE_PRIVATE).getString("items","").orEmpty();historyBox.text=if(s.isBlank())"لا توجد تنزيلات بعد." else s}}
    private fun copyToDownloads(file:File):Boolean {
        return try {
            val mime=when(file.extension.lowercase()){"mp4"->"video/mp4";"webm"->"video/webm";"m4a"->"audio/mp4";"mp3"->"audio/mpeg";else->"application/octet-stream"}
            val values=ContentValues().apply{put(MediaStore.MediaColumns.DISPLAY_NAME,file.name);put(MediaStore.MediaColumns.MIME_TYPE,mime);put(MediaStore.MediaColumns.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS+"/OR_om4r");put(MediaStore.MediaColumns.IS_PENDING,1)}
            val uri=contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,values)?:return false
            contentResolver.openOutputStream(uri).use{out->FileInputStream(file).use{input->input.copyTo(out!!)}}
            values.clear();values.put(MediaStore.MediaColumns.IS_PENDING,0);contentResolver.update(uri,values,null,null);true
        }catch(_:Exception){false}
    }
}

private object SimpleMath {
    fun eval(raw:String):String {
        val s=raw.replace("%","/100")
        if(s.isBlank()) throw IllegalArgumentException()
        val tokens=Regex("\\\\d+(?:\\\\.\\\\d+)?|[+*/-]").findAll(s).map{it.value}.toList()
        if(tokens.joinToString("")!=s.replace(" ","")) throw IllegalArgumentException()
        val values=java.util.Stack<Double>(); val ops=java.util.Stack<Char>()
        fun prec(c:Char)=if(c=='+'||c=='-')1 else 2
        fun apply(){val b=values.pop();val a=values.pop();values.push(when(ops.pop()){ '+'->a+b; '-'->a-b; '*'->a*b; '/'->a/b; else->throw IllegalArgumentException()})}
        var expectNumber=true
        for(t in tokens){
            if(t[0].isDigit()||t[0]=='.'){values.push(t.toDouble());expectNumber=false}
            else {
                val op=t[0]
                if(expectNumber && op=='-'){values.push(0.0)}
                else if(expectNumber)throw IllegalArgumentException()
                while(ops.isNotEmpty()&&prec(ops.peek())>=prec(op))apply()
                ops.push(op);expectNumber=true
            }
        }
        if(expectNumber)throw IllegalArgumentException()
        while(ops.isNotEmpty())apply()
        val v=values.pop()
        if(!v.isFinite())throw IllegalArgumentException()
        return if(v==v.toLong().toDouble()) v.toLong().toString() else "%.8f".format(java.util.Locale.US,v).trimEnd('0').trimEnd('.')
    }
}

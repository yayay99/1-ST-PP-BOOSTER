package com.stpp.booster

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.content.Intent
import android.view.Gravity
import android.widget.*

class GraphicsTuningActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("stpp_graphics_tuning", MODE_PRIVATE) }
    private var game = "FREE_FIRE"
    private val bg = 0xFF050912.toInt()
    private val card = 0xFF13243B.toInt()
    private val cyan = 0xFF5BD5FF.toInt()
    private val muted = 0xFF9BAEC4.toInt()
    private lateinit var body: LinearLayout
    private fun dp(v:Int) = (v*resources.displayMetrics.density).toInt()
    private fun key(s:String) = "${game}_${s}"
    private fun txt(s:String, size:Float, color:Int, bold:Boolean=false)=TextView(this).apply {
        text=s; textSize=size; setTextColor(color); if(bold) setTypeface(typeface,Typeface.BOLD)
    }
    private fun bg()=GradientDrawable().apply { setColor(card); cornerRadius=dp(13).toFloat(); setStroke(dp(1),0xFF294765.toInt()) }
    private fun section(s:String) { body.addView(txt(s,12f,cyan,true).apply { setPadding(0,dp(14),0,dp(7)) }) }
    private fun option(title:String, desc:String):LinearLayout {
        val box=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(12),dp(10),dp(12),dp(10)); background=bg() }
        box.addView(txt(title,12f,Color.WHITE,true)); box.addView(txt(desc,10f,muted))
        body.addView(box,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(7) }); return box
    }
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); game=prefs.getString("game","FREE_FIRE")?: "FREE_FIRE"; render() }
    private fun render() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(15),dp(18),dp(15),dp(18)); setBackgroundColor(bg) }
        root.addView(txt("GAME GRAPHICS",23f,Color.WHITE,true))
        root.addView(txt("TEXTURE FILTERING  •  CUSTOM VISUAL",10f,cyan,true))
        root.addView(txt("Profil rekomendasi terpisah untuk Free Fire dan Free Fire MAX.",11f,muted).apply { setPadding(0,dp(7),0,dp(12)) })
        val games=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        listOf("FREE FIRE" to "FREE_FIRE","FF MAX" to "FREE_FIRE_MAX").forEach { (label,id) ->
            val b=TextView(this).apply { text=label; gravity=Gravity.CENTER; textSize=9f; setTypeface(typeface,Typeface.BOLD); setTextColor(if(game==id) Color.BLACK else Color.WHITE); setPadding(dp(5),dp(12),dp(5),dp(12)); background=GradientDrawable().apply { setColor(if(game==id) cyan else card); cornerRadius=dp(9).toFloat() }; setOnClickListener { game=id; prefs.edit().putString("game",game).apply(); render() } }
            games.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(5) })
        }
        root.addView(games)
        val scroll=ScrollView(this).apply { isFillViewport=true }
        body=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(body); root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        section("GRAPHICS PRESET")
        val presetKey=key("preset")
        val presets=if(game=="MINECRAFT") listOf("LOW LAG","BALANCED","HIGH VISUAL","CUSTOM") else listOf("SMOOTH","BALANCED","HD","CUSTOM")
        val selected=prefs.getString(presetKey,"CUSTOM") ?: "CUSTOM"
        val pr=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        presets.forEach { p ->
            val b=TextView(this).apply { text=p; textSize=9f; gravity=Gravity.CENTER; setTextColor(if(selected==p) Color.BLACK else Color.WHITE); setPadding(dp(4),dp(12),dp(4),dp(12)); background=GradientDrawable().apply { setColor(if(selected==p) cyan else card); cornerRadius=dp(8).toFloat() }; setOnClickListener {
                val low=p=="SMOOTH" || p=="LOW LAG"; val high=p=="HD" || p=="HIGH VISUAL"
                prefs.edit().putString(presetKey,p).putInt(key("detail"),if(low)25 else if(high)90 else 60).putString(key("resolution"),if(low)"1/4" else if(high)"PENUH" else "1/2").apply(); render()
            } }
            pr.addView(b,LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
        }
        body.addView(pr)
        section("TARGET DETAIL TEKSTUR (REKOMENDASI)")
        val detail=prefs.getInt(key("detail"),60)
        val detailBox=option("Kualitas tekstur: $detail%","Geser untuk menyesuaikan target kualitas visual.")
        val value=txt("$detail%",11f,cyan,true); detailBox.addView(value)
        detailBox.addView(SeekBar(this).apply { max=100; progress=detail; progressTintList=android.content.res.ColorStateList.valueOf(cyan); thumbTintList=android.content.res.ColorStateList.valueOf(cyan); setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean) { value.text="$v%"; if(user) prefs.edit().putInt(key("detail"),v).putString(presetKey,"CUSTOM").apply() }
            override fun onStartTrackingTouch(s:SeekBar?) {}
            override fun onStopTrackingTouch(s:SeekBar?) {}
        }) })
        section("TARGET EFEK VISUAL (CATATAN PROFIL)")
        toggle("Pixel tajam","Preferensi profil saja; bukan pengubah grafis otomatis di Free Fire.","sharp",false)
        toggle("Batas detail tegas","Preferensi profil saja; tidak mengubah render game.","edges",false)
        toggle("Anisotropic filtering","Hanya catatan target; Free Fire tidak menyediakan kontrol universal dari aplikasi luar.","anisotropic",true)
        section("TARGET RESOLUSI TEKSTUR (REKOMENDASI)")
        val chosen=prefs.getString(key("resolution"),"PENUH") ?: "PENUH"
        val rr=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        listOf("PENUH","1/2","1/4","1/8","1/5").forEach { v ->
            rr.addView(TextView(this).apply { text=v; gravity=Gravity.CENTER; textSize=10f; setTextColor(if(chosen==v) Color.BLACK else Color.WHITE); setPadding(dp(5),dp(13),dp(5),dp(13)); background=GradientDrawable().apply { setColor(if(chosen==v) cyan else card); cornerRadius=dp(8).toFloat() }; setOnClickListener { prefs.edit().putString(key("resolution"),v).apply(); render() } },LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd=dp(4) })
        }
        body.addView(rr)
        section("GAME")
        body.addView(button(if(game=="MINECRAFT") "BUKA MINECRAFT" else if(game=="FREE_FIRE_MAX") "BUKA FREE FIRE MAX" else "BUKA FREE FIRE") {
            val pkg=when(game) { "MINECRAFT"->"com.mojang.minecraftpe"; "FREE_FIRE_MAX"->"com.dts.freefiremax"; else->"com.dts.freefireth" }
            val launch=packageManager.getLaunchIntentForPackage(pkg)
            if(launch!=null) startActivity(launch) else Toast.makeText(this,"Game tidak ditemukan.",Toast.LENGTH_LONG).show()
        })
        body.addView(button("SIMPAN PROFIL REKOMENDASI") { Toast.makeText(this,"Profil rekomendasi tersimpan untuk game yang dipilih.",Toast.LENGTH_LONG).show() })
        body.addView(txt(if(game=="FREE_FIRE_MAX") "Free Fire MAX: buka Settings > Graphics. Untuk FPS stabil, pilih Smooth dan High FPS sesuai kemampuan HP; turunkan Shadow bila tersedia." else "Free Fire: buka Settings > Graphics. Untuk FPS stabil, pilih Smooth dan High FPS sesuai kemampuan HP; matikan Shadow bila tersedia.",11f,Color.WHITE).apply { setPadding(dp(12),dp(11),dp(12),dp(11)); background=bg() })
        body.addView(txt("PENTING: pilihan di layar ini hanya menyimpan profil rekomendasi. Android tidak memberi akses universal untuk mengubah pengaturan grafis internal Free Fire/Free Fire MAX secara otomatis. Terapkan pilihan yang tersedia langsung di menu Graphics game.",10f,muted).apply { setPadding(0,dp(10),0,dp(12)) })
        setContentView(root)
    }
    private fun toggle(title:String,desc:String,id:String,default:Boolean) {
        val box=option(title,desc)
        box.addView(Switch(this).apply { isChecked=prefs.getBoolean(key(id),default); text=if(isChecked)"ON" else "OFF"; setTextColor(cyan); setOnCheckedChangeListener { _,v -> prefs.edit().putBoolean(key(id),v).apply(); text=if(v)"ON" else "OFF" } })
    }
    private fun button(label:String,click:()->Unit)=TextView(this).apply { text=label; gravity=Gravity.CENTER; textSize=11f; setTypeface(typeface,Typeface.BOLD); setTextColor(Color.BLACK); setPadding(dp(12),dp(14),dp(12),dp(14)); background=GradientDrawable().apply { setColor(cyan); cornerRadius=dp(10).toFloat() }; setOnClickListener { click() }; layoutParams=LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(7) } }
}
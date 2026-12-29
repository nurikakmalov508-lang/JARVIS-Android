package com.jarvis.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private var language = "ru-RU"
    private lateinit var status: TextView
    private lateinit var languageButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(4,18,25)
        window.navigationBarColor = Color.rgb(4,18,25)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28,32,28,28)
            setBackgroundColor(Color.rgb(4,18,25))
        }
        val title = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 36f
            setTextColor(Color.rgb(55,220,165))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "VOICE COMMAND SYSTEM"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Готов к работе"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0,34,0,20)
        }
        val start = Button(this).apply {
            text = "ВКЛЮЧИТЬ «ДЖАРВИС»"
            textSize = 17f
            setOnClickListener { requestVoicePermissions() }
        }
        val stop = Button(this).apply {
            text = "ОТКЛЮЧИТЬ ПРОСЛУШИВАНИЕ"
            setOnClickListener {
                stopService(Intent(this@MainActivity, WakeWordService::class.java).setAction(WakeWordService.ACTION_STOP))
                status.text = "Ожидание отключено"
            }
        }
        languageButton = Button(this).apply {
            text = "Язык: Русский"
            setOnClickListener {
                language = if (language == "ru-RU") "tg-TJ" else "ru-RU"
                text = if (language == "ru-RU") "Язык: Русский" else "Забон: Тоҷикӣ"
                status.text = if (language == "ru-RU") "Язык распознавания: русский" else "Забони шинохт: тоҷикӣ"
            }
        }
        val examples = TextView(this).apply {
            text = "Скажите: «Джарвис» — затем команду.\nПримеры: который час; открой YouTube; открой настройки Wi-Fi; поставь будильник на 7:30; таймер на 5 минут; найди Душанбе; открой карту."
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(8,28,8,8)
        }
        root.addView(title); root.addView(subtitle); root.addView(status)
        root.addView(start); root.addView(stop); root.addView(languageButton); root.addView(examples)
        setContentView(root)
    }

    private fun requestVoicePermissions() {
        val needed = mutableListOf<String>()
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.POST_NOTIFICATIONS)
        if (needed.isNotEmpty()) {
            requestPermissions(needed.toTypedArray(), 501)
            return
        }
        startWakeService()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 501) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) startWakeService()
            else status.text = "Для голосового режима нужно разрешить доступ к микрофону и уведомлениям."
        }
    }

    private fun startWakeService() {
        val i = Intent(this, WakeWordService::class.java)
            .setAction(WakeWordService.ACTION_START)
            .putExtra(WakeWordService.EXTRA_LANGUAGE, language)
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(i) else startService(i)
            status.text = "JARVIS активен. Скажите: «Джарвис»."
            if (Build.VERSION.SDK_INT >= 23) {
                val pm = getSystemService(POWER_SERVICE) as android.os.PowerManager
                if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                    try {
                        startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
                    } catch (_: Exception) {
                        startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            }
        } catch (_: Exception) {
            status.text = "Не удалось включить фоновый микрофон. Проверьте разрешения."
        }
    }
}
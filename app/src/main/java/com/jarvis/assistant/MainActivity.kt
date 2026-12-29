package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var language = "ru-RU"
    private lateinit var status: TextView
    private lateinit var answer: TextView
    private lateinit var languageButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(4, 18, 25)
        window.navigationBarColor = Color.rgb(4, 18, 25)
        tts = TextToSpeech(this, this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 32, 28, 28)
            setBackgroundColor(Color.rgb(4, 18, 25))
        }
        val title = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize = 32f
            setTextColor(Color.rgb(55, 220, 165))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "PERSONAL VOICE ASSISTANT"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Готов к работе"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 18)
        }
        answer = TextView(this).apply {
            text = "Нажми кнопку и скажи команду"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 16, 8, 30)
        }
        languageButton = Button(this).apply {
            text = "Язык: Русский"
            setOnClickListener {
                language = if (language == "ru-RU") "tg-TJ" else "ru-RU"
                text = if (language == "ru-RU") "Язык: Русский" else "Забон: Тоҷикӣ"
                status.text = if (language == "ru-RU") "Готов к работе" else "Омодаи кор"
            }
        }
        val listen = Button(this).apply {
            text = "🎙  СЛУШАТЬ"
            textSize = 18f
            setOnClickListener { listen() }
        }
        val openSettings = Button(this).apply {
            text = "Настройки телефона"
            setOnClickListener { openApp("com.android.settings") }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(answer)
        root.addView(listen)
        root.addView(languageButton)
        root.addView(openSettings)
        setContentView(root)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            tts?.language = Locale.UK
        }
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Распознавание речи недоступно"
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            startActivityForResult(intent, 10)
            status.text = if (language == "ru-RU") "Слушаю..." else "Гӯш мекунам..."
        } catch (_: Exception) {
            status.text = "Не удалось запустить распознавание речи"
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 10 || resultCode != RESULT_OK) return
        val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
        answer.text = spoken
        handleCommand(spoken.lowercase(Locale.ROOT))
    }

    private fun handleCommand(command: String) {
        val reply = when {
            command.contains("привет") || command.contains("салом") ->
                if (language == "ru-RU") "Здравствуйте. Чем могу помочь?" else "Салом. Чӣ хизмат карда метавонам?"
            command.contains("время") || command.contains("соат") ->
                java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(java.util.Date()).let {
                    if (language == "ru-RU") "Сейчас $it" else "Ҳоло соат $it"
                }
            command.contains("кто ты") || command.contains("ту кистӣ") ->
                "Я JARVIS, ваш голосовой помощник."
            command.contains("youtube") || command.contains("ютуб") ->
                if (openApp("com.google.android.youtube")) "Открываю YouTube" else "YouTube не найден"
            command.contains("instagram") ->
                if (openApp("com.instagram.android")) "Открываю Instagram" else "Instagram не найден"
            command.contains("настройки") || command.contains("танзимот") ->
                if (openApp("com.android.settings")) "Открываю настройки" else "Не удалось открыть настройки"
            command.contains("chrome") || command.contains("браузер") ->
                if (openApp("com.android.chrome")) "Открываю браузер" else "Браузер не найден"
            else -> if (language == "ru-RU")
                "Команду понял не полностью. Попробуйте сказать: открой YouTube, открой настройки или который час."
            else "Фармонро нафаҳмидам. Лутфан, бори дигар кӯшиш кунед."
        }
        answer.text = reply
        tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    private fun openApp(packageName: String): Boolean {
        return try {
            val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return false
            startActivity(launch)
            true
        } catch (_: Exception) { false }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

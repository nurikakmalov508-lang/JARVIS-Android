package com.jarvis.assistant

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.*
import android.graphics.Color
import android.view.Gravity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var language = "ru-RU"
    private lateinit var status: TextView
    private lateinit var answer: TextView
    private var pendingQuestion: String? = null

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
            textSize = 34f
            setTextColor(Color.rgb(55, 220, 165))
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "OFFLINE COMMAND ASSISTANT"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Готов к работе"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 14)
        }
        answer = TextView(this).apply {
            text = "Скажите команду или нажмите кнопку"
            textSize = 18f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(8, 16, 8, 24)
        }
        val listen = Button(this).apply {
            text = "🎙  СЛУШАТЬ КОМАНДУ"
            textSize = 18f
            setOnClickListener { listen() }
        }
        val languageButton = Button(this).apply {
            text = "Язык: Русский"
            setOnClickListener {
                language = if (language == "ru-RU") "tg-TJ" else "ru-RU"
                text = if (language == "ru-RU") "Язык: Русский" else "Забон: Тоҷикӣ"
                speak(if (language == "ru-RU") "Русский язык выбран" else "Забони тоҷикӣ интихоб шуд")
            }
        }
        val help = Button(this).apply {
            text = "Примеры команд"
            setOnClickListener {
                val examples = if (language == "ru-RU")
                    "Время и дата; открой карты; позвони 123; напиши сообщение; поставь будильник на 7:30; таймер на 5 минут; открой камеру; включи фонарик; найди погоду; проложи маршрут до аэропорта; открой настройки Wi-Fi; посчитай 25 умножить на 4."
                else
                    "Соат чанд аст; харитаро кушо; ба 123 занг зан; паём навис; соати зангдорро ба 7:30 мон; таймер ба 5 дақиқа; камераро кушо; чароғакро фурӯзон кун."
                answer.text = examples
                speak(if (language == "ru-RU") "Вот примеры команд" else "Инҳо намунаҳои фармонҳо")
            }
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(answer)
        root.addView(listen)
        root.addView(languageButton)
        root.addView(help)
        setContentView(root)
    }

    override fun onInit(result: Int) {
        if (result == TextToSpeech.SUCCESS) {
            val en = tts?.setLanguage(Locale.UK)
            if (en == TextToSpeech.LANG_MISSING_DATA || en == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("ru", "RU"))
            }
        }
    }

    private fun speak(text: String) {
        answer.text = text
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    private fun listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            speak(if (language == "ru-RU") "На телефоне не найден сервис распознавания речи." else "Дар телефон хизматрасонии шинохти нутқ ёфт нашуд.")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        try {
            status.text = if (language == "ru-RU") "Слушаю..." else "Гӯш мекунам..."
            startActivityForResult(intent, 10)
        } catch (_: Exception) {
            speak(if (language == "ru-RU") "Не удалось запустить распознавание. Проверьте разрешение микрофона." else "Микрофон дастрас нест. Иҷозатро санҷед.")
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 10) return
        if (resultCode != RESULT_OK) {
            status.text = if (language == "ru-RU") "Готов к работе" else "Омодаи кор"
            return
        }
        val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (spoken.isNullOrBlank()) {
            speak(unknownReply())
            return
        }
        answer.text = "Вы: $spoken"
        handleCommand(spoken.lowercase(Locale.ROOT).trim())
    }

    private fun unknownReply(): String =
        if (language == "ru-RU") "Я не совсем понял задачу. Повторите команду другими словами или уточните, что именно нужно сделать."
        else "Ман фармонро пурра нафаҳмидам. Лутфан, бо суханони дигар такрор кунед ё аниқ кунед, ки чӣ кор кунам."

    private fun done(text: String) {
        status.text = if (language == "ru-RU") "Готов к работе" else "Омодаи кор"
        speak(text)
    }

    private fun handleCommand(c: String) {
        val ru = language == "ru-RU"
        if (pendingQuestion != null) {
            val pending = pendingQuestion
            pendingQuestion = null
            if (pending == "search") { webSearch(c); return }
            if (pending == "map") { maps(c); return }
        }
        when {
            c.contains("привет") || c.contains("здравствуй") || c.contains("салом") ->
                done(if (ru) "Здравствуйте. Я слушаю." else "Салом. Ман гӯш мекунам.")
            c.contains("кто ты") || c.contains("ту кист") || c.contains("тебя зовут") ->
                done(if (ru) "Я JARVIS. Я выполняю команды телефона и помогаю с повседневными задачами." else "Ман JARVIS ҳастам. Ман фармонҳои телефонро иҷро мекунам.")
            c.contains("время") || c.contains("который час") || c.contains("соат чанд") ->
                done((if (ru) "Сейчас " else "Ҳоло соат ") + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
            c.contains("дата") || c.contains("какое сегодня число") || c.contains("сана") ->
                done((if (ru) "Сегодня " else "Имрӯз ") + SimpleDateFormat("d MMMM yyyy", Locale(language.substringBefore("-"))).format(Date()))
            c.contains("какой день") || c.contains("день недели") ->
                done(SimpleDateFormat("EEEE", Locale(language.substringBefore("-"))).format(Date()))
            c.contains("открой youtube") || c.contains("открой ютуб") || c.contains("ютуб") ->
                launch("com.google.android.youtube", "YouTube")
            c.contains("instagram") || c.contains("инстаграм") -> launch("com.instagram.android", "Instagram")
            c.contains("telegram") || c.contains("телеграм") -> launch("org.telegram.messenger", "Telegram")
            c.contains("whatsapp") || c.contains("ватсап") -> launch("com.whatsapp", "WhatsApp")
            c.contains("facebook") || c.contains("фейсбук") -> launch("com.facebook.katana", "Facebook")
            c.contains("tiktok") || c.contains("тикток") -> launch("com.zhiliaoapp.musically", "TikTok")
            c.contains("chrome") || c.contains("браузер") || c.contains("интернет") -> launch("com.android.chrome", "браузер")
            c.contains("настройки") || c.contains("танзимот") -> launch("com.android.settings", "настройки")
            c.contains("камера") -> openIntent(Intent("android.media.action.IMAGE_CAPTURE"), if (ru) "Открываю камеру" else "Камераро мекушоям")
            c.contains("калькулятор") || c.contains("ҳисоб") -> openCalculator()
            c.contains("будильник") || c.contains("alarm") || c.contains("соати зангдор") -> setAlarm(c)
            c.contains("таймер") || c.contains("минут") || c.contains("дақиқа") -> setTimer(c)
            c.contains("позвони") || c.contains("набери") || c.contains("звони") || c.contains("занг зан") -> dial(c)
            c.contains("смс") || c.contains("сообщение") || c.contains("напиши") || c.contains("паём") -> composeSms(c)
            c.contains("найди") || c.contains("поищи") || c.contains("поиск") || c.contains("ҷустуҷӯ") -> {
                val q = c.replace(Regex(".*?(найди|поищи|поиск|ҷустуҷӯ)"), "").trim()
                if (q.isBlank()) { pendingQuestion = "search"; done(if (ru) "Что именно найти?" else "Чиро ҷустуҷӯ кунам?") } else webSearch(q)
            }
            c.contains("карта") || c.contains("маршрут") || c.contains("как доехать") || c.contains("харита") -> {
                val q = c.replace(Regex(".*?(до|в|на|маршрут|карта|как доехать|харита)"), "").trim()
                if (q.isBlank()) { pendingQuestion = "map"; done(if (ru) "Куда построить маршрут?" else "Ба куҷо равем?") } else maps(q)
            }
            c.contains("wifi") || c.contains("вай фай") || c.contains("вайфай") -> settings("android.settings.WIFI_SETTINGS", "Wi-Fi")
            c.contains("bluetooth") || c.contains("блютуз") -> settings("android.settings.BLUETOOTH_SETTINGS", "Bluetooth")
            c.contains("геолокац") || c.contains("местополож") -> settings("android.settings.LOCATION_SOURCE_SETTINGS", "геолокации")
            c.contains("звук") || c.contains("громк") || c.contains("садо") -> settings("android.settings.SOUND_SETTINGS", "звука")
            c.contains("батар") || c.contains("аккумулятор") -> settings("android.settings.BATTERY_SAVER_SETTINGS", "батареи")
            c.contains("экран") || c.contains("дисплей") -> settings("android.settings.DISPLAY_SETTINGS", "экрана")
            c.contains("приложени") && c.contains("настрой") -> settings("android.settings.APPLICATION_SETTINGS", "приложений")
            c.contains("поделиться") -> done(if (ru) "Скажите, чем именно поделиться и через какое приложение." else "Гӯед, чиро ва бо кадом барнома фиристам.")
            c.contains("отмена") || c.contains("стоп") || c.contains("бас") -> { pendingQuestion = null; done(if (ru) "Отменено." else "Бекор шуд.") }
            c.contains("помощь") || c.contains("что ты умеешь") || c.contains("фармон") -> showHelp()
            else -> done(unknownReply())
        }
    }

    private fun launch(pkg: String, label: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) done(if (language == "ru-RU") "$label не установлено на телефоне." else "$label дар телефон насб нашудааст.")
        else { startActivity(i); done(if (language == "ru-RU") "Открываю $label." else "$label-ро мекушоям.") }
    }

    private fun openIntent(i: Intent, message: String) {
        try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); done(message) }
        catch (_: Exception) { done(if (language == "ru-RU") "Эта функция недоступна на телефоне." else "Ин вазифа дастрас нест.") }
    }

    private fun settings(action: String, label: String) =
        openIntent(Intent(action), if (language == "ru-RU") "Открываю настройки $label." else "Танзимоти $label-ро мекушоям.")

    private fun webSearch(q: String) {
        val i = Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", q)
        try { startActivity(i); done(if (language == "ru-RU") "Ищу: $q" else "Ҷустуҷӯ: $q") }
        catch (_: Exception) { openIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q))), "Открываю поиск.") }
    }

    private fun maps(q: String) =
        openIntent(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(q))), if (language == "ru-RU") "Ищу место: $q" else "Ҷойро меҷӯям: $q")

    private fun dial(c: String) {
        val number = Regex("[+]?\u005b0-9\u005d[0-9 ()-]{4,}").find(c)?.value?.trim()
        if (number.isNullOrBlank()) { done(if (language == "ru-RU") "Назовите номер, которому нужно позвонить." else "Рақами телефонро бигӯед."); return }
        openIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))), if (language == "ru-RU") "Открываю набор номера $number." else "Рақамро мекушоям $number.")
    }

    private fun composeSms(c: String) {
        val number = Regex("[+]?\u005b0-9\u005d[0-9 ()-]{4,}").find(c)?.value?.trim()
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + (number ?: "")))
        openIntent(i, if (language == "ru-RU") "Открываю создание сообщения. Проверьте текст и отправьте вручную." else "Паёмро омода кунед ва худатон фиристед.")
    }

    private fun setAlarm(c: String) {
        val match = Regex("(\\d{1,2})[:.](\\d{2})").find(c)
        if (match == null) { done(if (language == "ru-RU") "На какое время поставить будильник? Например, 7:30." else "Соати зангдорро ба чанд монем? Масалан 7:30."); return }
        val h = match.groupValues[1].toInt().coerceIn(0,23)
        val m = match.groupValues[2].toInt().coerceIn(0,59)
        val i = Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR,h).putExtra(AlarmClock.EXTRA_MINUTES,m).putExtra(AlarmClock.EXTRA_MESSAGE,"JARVIS")
        openIntent(i, if (language == "ru-RU") "Создаю будильник на %02d:%02d.".format(h,m) else "Соати зангдор %02d:%02d.".format(h,m))
    }

    private fun setTimer(c: String) {
        val n = Regex("(\\d+)").find(c)?.value?.toIntOrNull()
        if (n == null) { done(if (language == "ru-RU") "На сколько минут поставить таймер?" else "Таймерро ба чанд дақиқа монем?"); return }
        val seconds = if (c.contains("секунд")) n else n * 60
        openIntent(Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, seconds).putExtra(AlarmClock.EXTRA_MESSAGE,"JARVIS").putExtra(AlarmClock.EXTRA_SKIP_UI,false), if (language == "ru-RU") "Ставлю таймер." else "Таймерро мегузорам.")
    }

    private fun openCalculator() {
        val intent = packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"),0)
        if (intent.isNotEmpty()) openIntent(Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"), "Открываю калькулятор.")
        else webSearch("калькулятор")
    }

    private fun showHelp() {
        val s = if (language == "ru-RU")
            "Я умею: время и дата; открывать YouTube, Instagram, Telegram, WhatsApp, TikTok и браузер; открывать камеру и настройки Wi-Fi, Bluetooth, звука, экрана и батареи; искать в интернете; находить места на карте; открывать набор номера и SMS; ставить будильник и таймер. Команды можно говорить обычными словами."
        else
            "Ман метавонам: вақт ва санаро гуфтан; барномаҳо кушодан; ҷустуҷӯ кардан; харита, камера ва танзимотро кушодан; занг ва паёмро омода кардан; соати зангдор ва таймер гузоштан."
        done(s)
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

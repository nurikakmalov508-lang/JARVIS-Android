package com.jarvis.assistant

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WakeWordService : Service(), RecognitionListener, TextToSpeech.OnInitListener {
    companion object {
        const val ACTION_START = "com.jarvis.assistant.START_WAKE"
        const val ACTION_STOP = "com.jarvis.assistant.STOP_WAKE"
        const val EXTRA_LANGUAGE = "language"
        private const val CHANNEL = "jarvis_voice"
        private const val NOTIFICATION_ID = 4102
    }
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var language = "ru-RU"
    private var waitingForCommand = false
    private var speaking = false
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "JARVIS — голосовое ожидание", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "JARVIS:WakeListening")
        wakeLock?.acquire()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        language = intent?.getStringExtra(EXTRA_LANGUAGE) ?: language
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle("JARVIS активен")
            .setContentText("Ожидаю вызов «Джарвис». Нажмите, чтобы открыть приложение.")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        else startForeground(NOTIFICATION_ID, notification)
        startRecognition()
        return START_STICKY
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(if (language == "ru-RU") Locale("ru", "RU") else Locale("tg", "TJ"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) tts?.setLanguage(Locale.UK)
        }
    }

    private fun say(message: String) {
        speaking = true
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
        handler.postDelayed({ speaking = false; startRecognition() }, 1600L + message.length * 48L)
    }

    private fun startRecognition() {
        if (speaking || !SpeechRecognizer.isRecognitionAvailable(this)) {
            handler.postDelayed({ startRecognition() }, 2500); return
        }
        try {
            if (recognizer == null) {
                recognizer = SpeechRecognizer.createSpeechRecognizer(this)
                recognizer?.setRecognitionListener(this)
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            }
            recognizer?.startListening(intent)
        } catch (_: Exception) { handler.postDelayed({ startRecognition() }, 1800) }
    }

    override fun onResults(results: android.os.Bundle?) {
        val phrase = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.lowercase(Locale.ROOT)?.trim().orEmpty()
        if (phrase.isBlank()) { startRecognition(); return }
        if (waitingForCommand) { waitingForCommand = false; execute(phrase); return }
        val wake = listOf("джарвис", "jarvis", "ҷарвис")
        val found = wake.firstOrNull { phrase.contains(it) }
        if (found != null) {
            val command = phrase.substringAfter(found).trim().trim(',', '.', ' ', '!')
            if (command.isNotBlank()) execute(command)
            else { waitingForCommand = true; say(if (language == "ru-RU") "Слушаю вас." else "Гӯш мекунам.") }
        } else startRecognition()
    }

    private fun execute(command: String) {
        val ru = language == "ru-RU"
        when {
            command.contains("привет") || command.contains("салом") -> say(if (ru) "Здравствуйте. Я слушаю." else "Салом. Ман гӯш мекунам.")
            command.contains("время") || command.contains("который час") || command.contains("соат") ->
                say((if (ru) "Сейчас " else "Ҳоло соат ") + SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
            command.contains("дата") || command.contains("число") || command.contains("сана") ->
                say((if (ru) "Сегодня " else "Имрӯз ") + SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(Date()))
            command.contains("youtube") || command.contains("ютуб") -> openApp("com.google.android.youtube", "YouTube")
            command.contains("instagram") || command.contains("инстаграм") -> openApp("com.instagram.android", "Instagram")
            command.contains("telegram") || command.contains("телеграм") -> openApp("org.telegram.messenger", "Telegram")
            command.contains("whatsapp") || command.contains("ватсап") -> openApp("com.whatsapp", "WhatsApp")
            command.contains("tiktok") || command.contains("тикток") -> openApp("com.zhiliaoapp.musically", "TikTok")
            command.contains("chrome") || command.contains("браузер") || command.contains("интернет") -> openApp("com.android.chrome", "браузер")
            command.contains("настройки") || command.contains("танзимот") -> openAction("android.settings.SETTINGS", if (ru) "Открываю настройки." else "Танзимотро мекушоям.")
            command.contains("wifi") || command.contains("вай фай") -> openAction("android.settings.WIFI_SETTINGS", if (ru) "Открываю настройки Wi-Fi." else "Танзимоти Wi-Fi.")
            command.contains("bluetooth") || command.contains("блютуз") -> openAction("android.settings.BLUETOOTH_SETTINGS", if (ru) "Открываю Bluetooth." else "Bluetooth-ро мекушоям.")
            command.contains("камера") -> openAction("android.media.action.IMAGE_CAPTURE", if (ru) "Открываю камеру." else "Камераро мекушоям.")
            command.contains("будильник") || command.contains("alarm") -> {
                val match = Regex("(\\d{1,2})[:.](\\d{2})").find(command)
                if (match == null) say(if (ru) "На какое время поставить будильник?" else "Соати зангдорро ба чанд монем?")
                else {
                    val h = match.groupValues[1].toInt().coerceIn(0,23); val m = match.groupValues[2].toInt().coerceIn(0,59)
                    try {
                        val i = Intent(android.provider.AlarmClock.ACTION_SET_ALARM).putExtra(android.provider.AlarmClock.EXTRA_HOUR,h).putExtra(android.provider.AlarmClock.EXTRA_MINUTES,m).putExtra(android.provider.AlarmClock.EXTRA_MESSAGE,"JARVIS").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(i); say(if (ru) "Создаю будильник." else "Соати зангдорро мегузорам.")
                    } catch (_: Exception) { say(if (ru) "Не удалось открыть будильник." else "Соати зангдор дастрас нест.") }
                }
            }
            command.contains("таймер") || command.contains("минут") || command.contains("дақиқа") -> {
                val n = Regex("(\\d+)").find(command)?.value?.toIntOrNull()
                if (n == null) say(if (ru) "На сколько минут поставить таймер?" else "Таймерро ба чанд дақиқа монем?")
                else try {
                    startActivity(Intent(android.provider.AlarmClock.ACTION_SET_TIMER).putExtra(android.provider.AlarmClock.EXTRA_LENGTH,n*60).putExtra(android.provider.AlarmClock.EXTRA_SKIP_UI,false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    say(if (ru) "Ставлю таймер." else "Таймерро мегузорам.")
                } catch (_: Exception) { say(if (ru) "Таймер недоступен." else "Таймер дастрас нест.") }
            }
            command.startsWith("найди ") || command.startsWith("поищи ") || command.startsWith("search ") -> {
                val q = command.substringAfter(' ')
                try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/search?q=" + android.net.Uri.encode(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); say(if (ru) "Ищу в интернете." else "Дар интернет меҷӯям.") }
                catch (_: Exception) { say(if (ru) "Не удалось открыть поиск." else "Ҷустуҷӯ кушода нашуд.") }
            }
            command.contains("карта") || command.contains("маршрут") || command.contains("харита") -> {
                val q = command.substringAfter("до", "").ifBlank { command.substringAfter("ба", "") }.ifBlank { command }
                try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(q))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); say(if (ru) "Открываю карту." else "Харитаро мекушоям.") }
                catch (_: Exception) { say(if (ru) "Карты недоступны." else "Харита дастрас нест.") }
            }
            command.contains("помощь") || command.contains("что ты умеешь") -> say(if (ru) "Я могу открывать приложения и настройки, сообщать время и дату, ставить будильник и таймер, искать в интернете и открывать карты." else "Ман метавонам барномаҳо ва танзимотро кушоям, вақтро гӯям, соати зангдор ва таймер гузорам.")
            command.contains("стоп") || command.contains("отмена") -> say(if (ru) "Хорошо. Я продолжаю ждать вызов." else "Хуб. Ман интизори фармон мемонам.")
            else -> say(if (ru) "Я не понял команду. Повторите её или уточните, что именно нужно сделать." else "Ман фармонро нафаҳмидам. Лутфан, такрор кунед ё аниқ кунед, ки чӣ кор кунам.")
        }
    }

    private fun openApp(pkg: String, label: String) {
        val i = packageManager.getLaunchIntentForPackage(pkg)
        if (i == null) say(if (language == "ru-RU") "$label не установлено." else "$label насб нашудааст.")
        else try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); say(if (language == "ru-RU") "Открываю $label." else "$label-ро мекушоям.") }
        catch (_: Exception) { say(if (language == "ru-RU") "Не удалось открыть $label." else "$label кушода нашуд.") }
    }

    private fun openAction(action: String, message: String) {
        try { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); say(message) }
        catch (_: Exception) { say(if (language == "ru-RU") "Эта функция недоступна." else "Ин вазифа дастрас нест.") }
    }

    override fun onError(error: Int) {
        if (!speaking) handler.postDelayed({ startRecognition() }, if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500 else 1000)
    }
    override fun onReadyForSpeech(params: android.os.Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onPartialResults(partialResults: android.os.Bundle?) {}
    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null); recognizer?.destroy(); recognizer = null
        tts?.stop(); tts?.shutdown()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        wakeLock = null
        super.onDestroy()
    }
    override fun onBind(intent: Intent?): IBinder? = null
}
package com.hassan.jarvis

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.animation.ValueAnimator
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.util.Locale
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private lateinit var input: EditText
    private lateinit var orb: JarvisOrb
    private var tts: TextToSpeech? = null
    private val worker = Executors.newSingleThreadExecutor()
    private val cyan = Color.rgb(66, 220, 255)
    private val bg = Color.rgb(3, 8, 22)
    private val panel = Color.rgb(12, 24, 45)
    private val requestVoice = 501
    private var busy = false
    private var speakReplies = true
    private var apiKey = ""
    private var modelName = "gemini-3-flash-preview"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        apiKey = readSecret()
        showDashboard()
    }

    private fun rounded(color: Int, radius: Float = 22f): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius; setStroke(1, Color.argb(70, 70, 210, 255)) }

    private fun label(value: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun showDashboard() {
        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(3, 8, 22))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 22, 20, 22)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(3, 8, 25), Color.rgb(8, 24, 48), Color.rgb(2, 7, 18)))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val heading = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, -2, 1f) }
        heading.addView(label("J.A.R.V.I.S", 30f, cyan, true))
        heading.addView(label("PERSONAL AI • VOICE INTELLIGENCE", 10f, Color.LTGRAY, true))
        val settings = Button(this).apply {
            text = "⚙"; textSize = 21f; setTextColor(cyan); background = rounded(Color.rgb(13, 34, 58), 18f)
            setOnClickListener { showSettings() }
        }
        header.addView(heading); header.addView(settings, LinearLayout.LayoutParams(54, 50))
        root.addView(header)

        status = label("● SYSTEM ONLINE     •     READY", 11f, Color.rgb(105, 240, 180), true).apply {
            gravity = Gravity.CENTER; setPadding(12, 14, 12, 14); background = rounded(Color.rgb(10, 30, 49), 24f)
        }
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })

        val orbPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = rounded(Color.argb(100, 9, 31, 57), 28f)
            setPadding(8, 4, 8, 2)
        }
        orb = JarvisOrb(this)
        orbPanel.addView(orb, LinearLayout.LayoutParams(-1, 245))
        orbPanel.addView(label("JARVIS CORE  /  NEURAL INTERFACE", 11f, cyan, true).apply {
            gravity = Gravity.CENTER; setPadding(0, 0, 0, 12)
        })
        root.addView(orbPanel, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 18 })

        val quick = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        quick.addView(infoTile("VOICE", "READY"), LinearLayout.LayoutParams(0, 66, 1f).apply { marginEnd = 6 })
        quick.addView(infoTile("AI CORE", if (apiKey.isBlank()) "NOT LINKED" else "CONNECTED"), LinearLayout.LayoutParams(0, 66, 1f).apply { marginStart = 3; marginEnd = 3 })
        quick.addView(infoTile("TOOLS", "4 APPS"), LinearLayout.LayoutParams(0, 66, 1f).apply { marginStart = 6 })
        root.addView(quick, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })

        root.addView(label("LIVE CONVERSATION", 11f, cyan, true).apply { setPadding(2, 18, 0, 9) })
        conversation = label("JARVIS  •  SYSTEM MESSAGE\nHello. I am ready. Connect your Gemini API in Settings to start AI conversations.", 14f).apply {
            setPadding(16, 16, 16, 16); background = rounded(Color.rgb(10, 25, 45), 20f)
        }
        root.addView(conversation, LinearLayout.LayoutParams(-1, 150))

        input = EditText(this).apply {
            hint = "Ask JARVIS anything…"; setHintTextColor(Color.rgb(130, 155, 180)); setTextColor(Color.WHITE)
            textSize = 15f; setSingleLine(true); setPadding(16, 14, 16, 14); background = rounded(Color.rgb(12, 29, 50), 18f)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })

        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(actionButton("➤  SEND", cyan) { sendMessage() }, LinearLayout.LayoutParams(0, 54, 1f).apply { marginEnd = 6 })
        row1.addView(actionButton("🎙  TALK", Color.rgb(17, 82, 119)) { startVoiceInput() }, LinearLayout.LayoutParams(0, 54, 1f).apply { marginStart = 6 })
        root.addView(row1, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 10 })

        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(actionButton("PHONE CONTROL", Color.rgb(15, 47, 73)) { showPhoneTools() }, LinearLayout.LayoutParams(0, 48, 1f).apply { marginEnd = 5 })
        row2.addView(actionButton("STOP VOICE", Color.rgb(68, 34, 52)) {
            tts?.stop(); status.text = "● SPEECH STOPPED"
        }, LinearLayout.LayoutParams(0, 48, 1f).apply { marginStart = 5 })
        root.addView(row2, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
        root.addView(label("SECURE • PERSONAL • JARVIS", 9f, Color.rgb(105, 145, 175), true).apply {
            gravity = Gravity.CENTER; setPadding(0, 18, 0, 4)
        })
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        shell.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(shell)
    }

    private fun infoTile(title: String, value: String): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = rounded(Color.rgb(10, 29, 49), 16f); setPadding(5, 8, 5, 8)
        }
        box.addView(label(title, 9f, Color.rgb(125, 170, 195), true))
        box.addView(label(value, 10f, cyan, true).apply { setPadding(0, 5, 0, 0) })
        return box
    }

    private fun actionButton(textValue: String, color: Int, click: () -> Unit) =
        Button(this).apply {
            text = textValue; textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(if (color == cyan) Color.rgb(2, 14, 28) else Color.WHITE)
            background = rounded(color, 16f); setOnClickListener { click() }
        }

    private fun showSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 10, 22, 8)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(9, 22, 40), Color.rgb(15, 37, 60)))
        }
        val key = EditText(this).apply {
            hint = "Paste your Gemini API key here"; setSingleLine(true); inputType = 129
            setText(apiKey); textSize = 14f; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        val model = EditText(this).apply {
            hint = "Gemini model"; setSingleLine(true); setText(modelName)
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
        }
        val speak = CheckBox(this).apply {
            text = "Speak AI replies aloud"; setTextColor(Color.WHITE); isChecked = speakReplies
        }
        box.addView(label("AI PROVIDER", 11f, cyan, true))
        box.addView(label("Google Gemini API", 15f, Color.WHITE, true).apply { setPadding(0, 6, 0, 12) })
        box.addView(label("API KEY", 10f, cyan, true))
        box.addView(key)
        val getKey = TextView(this).apply {
            text = "＋  GET FREE GEMINI API KEY"
            textSize = 12f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Color.rgb(82, 220, 255))
            setPadding(0, 14, 0, 16)
            setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/app/apikey"))) }
                catch (_: Exception) { Toast.makeText(this@MainActivity, "Could not open browser", Toast.LENGTH_SHORT).show() }
            }
        }
        box.addView(getKey)
        box.addView(label("MODEL NAME", 10f, cyan, true))
        box.addView(model)
        box.addView(speak)
        box.addView(label("Your API key is encrypted and saved on this phone. Free-tier availability and limits are controlled by Google.", 10f, Color.LTGRAY).apply {
            setPadding(0, 8, 0, 0)
        })
        AlertDialog.Builder(this).setTitle("J.A.R.V.I.S  •  CONTROL CENTER").setView(box)
            .setPositiveButton("SAVE SETTINGS") { _, _ ->
                apiKey = key.text.toString().trim()
                modelName = model.text.toString().trim().ifBlank { "gemini-3-flash-preview" }
                speakReplies = speak.isChecked
                saveSecret(apiKey)
                status.text = if (apiKey.isNotBlank()) "● GEMINI KEY SAVED • READY" else "● API KEY NOT SET"
                Toast.makeText(this, "JARVIS settings saved", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("TEST CONNECTION") { _, _ ->
                apiKey = key.text.toString().trim()
                modelName = model.text.toString().trim().ifBlank { "gemini-3-flash-preview" }
                speakReplies = speak.isChecked
                saveSecret(apiKey)
                testApi()
            }
            .setNegativeButton("CLOSE", null).show()
    }

    private fun showPhoneTools() {
        val options = arrayOf("Open YouTube", "Open WhatsApp", "Open Chrome", "Open Google Maps", "Wi-Fi settings", "Bluetooth settings", "All device settings")
        AlertDialog.Builder(this).setTitle("PHONE TOOLS")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> openApp("com.google.android.youtube")
                    1 -> openApp("com.whatsapp")
                    2 -> openApp("com.android.chrome")
                    3 -> openApp("com.google.android.apps.maps")
                    4 -> launchSettings(Settings.ACTION_WIFI_SETTINGS)
                    5 -> launchSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
                    6 -> launchSettings(Settings.ACTION_SETTINGS)
                }
            }.show()
    }

    private fun openApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch)
        else Toast.makeText(this, "This app is not installed", Toast.LENGTH_SHORT).show()
    }

    private fun launchSettings(action: String) {
        try { startActivity(Intent(action)) } catch (_: Exception) {
            Toast.makeText(this, "Setting not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty() || busy) return
        input.setText("")
        if (handleLocalCommand(message)) return
        conversation.text = "YOU: $message\n\nJARVIS: Thinking…"
        if (apiKey.isBlank()) {
            conversation.text = "YOU: $message\n\nJARVIS: Please add your Gemini API key in Settings first."
            status.text = "● API KEY REQUIRED"
            return
        }
        busy = true
        status.text = "● JARVIS IS THINKING…"
        orb.listening = true
        worker.execute {
            val answer = callGemini(message)
            runOnUiThread {
                busy = false; orb.listening = false
                conversation.text = "YOU: $message\n\nJARVIS: $answer"
                status.text = if (answer.startsWith("Connection error")) "● CONNECTION ISSUE" else "● RESPONSE RECEIVED"
                if (speakReplies && !answer.startsWith("Connection error")) speak(answer)
            }
        }
    }

    private fun handleLocalCommand(message: String): Boolean {
        val m = message.lowercase(Locale.ROOT)
        when {
            m.contains("open youtube") || m == "youtube" -> { openApp("com.google.android.youtube"); localReply("Opening YouTube."); return true }
            m.contains("open whatsapp") || m == "whatsapp" -> { openApp("com.whatsapp"); localReply("Opening WhatsApp."); return true }
            m.contains("open chrome") || m == "chrome" -> { openApp("com.android.chrome"); localReply("Opening Chrome."); return true }
            m.contains("open maps") || m.contains("open google maps") -> { openApp("com.google.android.apps.maps"); localReply("Opening Maps."); return true }
            m.contains("open settings") || m == "phone settings" -> { launchSettings(Settings.ACTION_SETTINGS); localReply("Opening device settings."); return true }
            m.contains("wifi settings") || m.contains("wi-fi settings") -> { launchSettings(Settings.ACTION_WIFI_SETTINGS); localReply("Opening Wi-Fi settings."); return true }
            m == "stop" || m.contains("shut up") || m.contains("stop speaking") -> { tts?.stop(); localReply("Speech stopped."); return true }
        }
        return false
    }

    private fun localReply(text: String) {
        conversation.text = "JARVIS: $text"; status.text = "● PHONE COMMAND"
        if (speakReplies) speak(text)
    }

    private fun callGemini(prompt: String): String {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/${modelName}:generateContent"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 15000; readTimeout = 45000
                doOutput = true; setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            val contents = JSONObject().put("contents", JSONArray().put(
                JSONObject().put("role", "user").put("parts", JSONArray().put(
                    JSONObject().put("text", "You are JARVIS, a helpful, concise mobile AI assistant. Reply in the same language as the user. Be clear that you cannot perform phone actions unless a supported command is available. User says: $prompt")
                ))
            )).put("generationConfig", JSONObject().put("maxOutputTokens", 700))
            connection.outputStream.use { it.write(contents.toString().toByteArray(StandardCharsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val detail = try { JSONObject(raw).getJSONObject("error").optString("message", "HTTP $code") } catch (_: Exception) { "HTTP $code" }
                "Connection error: $detail"
            } else {
                val root = JSONObject(raw)
                root.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0).optString("text", "I could not create a response.")
            }
        } catch (e: Exception) {
            "Connection error: ${e.message ?: "Please check internet and API settings."}"
        } finally { connection?.disconnect() }
    }

    private fun testApi() {
        if (apiKey.isBlank()) { Toast.makeText(this, "Enter API key first", Toast.LENGTH_SHORT).show(); return }
        status.text = "● TESTING GEMINI CONNECTION…"
        worker.execute {
            val result = callGemini("Reply with: JARVIS connection test successful.")
            runOnUiThread {
                conversation.text = "JARVIS API TEST:\n$result"
                status.text = if (result.startsWith("Connection error")) "● API TEST FAILED" else "● GEMINI CONNECTED"
                if (!result.startsWith("Connection error")) speak("Connection test successful.")
            }
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        try { startActivityForResult(intent, requestVoice) }
        catch (_: Exception) { status.text = "● SPEECH RECOGNITION UNAVAILABLE" }
    }

    @Deprecated("Kept for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestVoice && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) { input.setText(spoken); sendMessage() }
        }
    }

    private fun speak(text: String) {
        tts?.speak(text.take(2500), TextToSpeech.QUEUE_FLUSH, null, "jarvis_reply")
    }

    override fun onInit(code: Int) {
        if (code == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    private fun saveSecret(value: String) {
        try {
            val key = getSecretKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
            val packed = cipher.iv + encrypted
            getSharedPreferences("jarvis_secure", MODE_PRIVATE).edit()
                .putString("gemini_key", Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
        } catch (_: Exception) { status.text = "● SECURE KEY STORAGE ERROR" }
    }

    private fun readSecret(): String {
        return try {
            val packed = getSharedPreferences("jarvis_secure", MODE_PRIVATE).getString("gemini_key", null) ?: return ""
            val bytes = Base64.decode(packed, Base64.NO_WRAP)
            val iv = bytes.copyOfRange(0, 12)
            val payload = bytes.copyOfRange(12, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(payload), StandardCharsets.UTF_8)
        } catch (_: Exception) { "" }
    }

    private fun getSecretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = "jarvis_gemini_key"
        val existing = store.getKey(alias, null)
        if (existing is SecretKey) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    override fun onDestroy() {
        tts?.stop(); tts?.shutdown(); worker.shutdownNow()
        super.onDestroy()
    }

    class JarvisOrb(context: android.content.Context) : View(context) {
        var listening = false
            set(value) { field = value; invalidate() }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var angle = 0f
        private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 6500; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
            addUpdateListener { angle = it.animatedValue as Float; invalidate() }
        }
        init { animator.start() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f; val cy = height / 2f
            val radius = minOf(width, height) * 0.30f
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.4f
            paint.color = Color.argb(80, 65, 210, 255)
            canvas.drawCircle(cx, cy, radius * 1.48f, paint)
            canvas.drawCircle(cx, cy, radius * 1.18f, paint)
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(cx, cy, radius,
                intArrayOf(Color.argb(210, 20, 145, 220), Color.argb(95, 12, 75, 140), Color.argb(8, 5, 20, 50)),
                floatArrayOf(0f, 0.58f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius, paint)
            paint.shader = null
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 2.2f
            paint.color = if (listening) Color.WHITE else Color.rgb(65, 220, 255)
            canvas.save(); canvas.rotate(angle, cx, cy)
            val oval = RectF(cx-radius*1.30f, cy-radius*0.60f, cx+radius*1.30f, cy+radius*0.60f)
            canvas.drawOval(oval, paint)
            canvas.restore()
            paint.style = Paint.Style.FILL
            for (i in 0..11) {
                val a = Math.toRadians((angle + i * 30.0))
                val rr = radius * (1.28f + (i % 3) * 0.08f)
                val x = cx + kotlin.math.cos(a).toFloat() * rr
                val y = cy + kotlin.math.sin(a).toFloat() * rr * 0.62f
                paint.color = if (i % 3 == 0) Color.WHITE else Color.rgb(55, 210, 255)
                canvas.drawCircle(x, y, if (i % 3 == 0) 4.2f else 2.6f, paint)
            }
            paint.color = Color.WHITE; paint.textSize = 11f; paint.textAlign = Paint.Align.CENTER
            canvas.drawText(if (listening) "PROCESSING" else "J.A.R.V.I.S", cx, cy + radius + 42f, paint)
        }
    }
}
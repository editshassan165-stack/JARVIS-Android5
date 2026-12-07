package com.hassan.jarvis

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var status: TextView
    private lateinit var conversation: TextView
    private lateinit var input: EditText
    private var tts: TextToSpeech? = null

    private val cyan = Color.rgb(70, 220, 255)
    private val bg = Color.rgb(4, 10, 24)
    private val panel = Color.rgb(12, 25, 47)
    private val requestVoice = 501

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        showDashboard()
    }

    private fun showDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22, 26, 22, 22)
            setBackgroundColor(bg)
        }

        val title = TextView(this).apply {
            text = "J.A.R.V.I.S"
            textSize =  thirtyTwo()
            setTextColor(cyan)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "PERSONAL AI ASSISTANT"
            textSize = 12f
            letterSpacing = 0.18f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 5, 0, 22)
        }

        status = TextView(this).apply {
            text = "SYSTEM ONLINE • DASHBOARD READY"
            textSize = 12f
            setTextColor(Color.rgb(100, 240, 170))
            gravity = Gravity.CENTER
            setPadding(12, 12, 12, 12)
            setBackgroundColor(panel)
        }

        val orb = TextView(this).apply {
            text = "◉"
            textSize = 76f
            setTextColor(cyan)
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 12)
        }

        val section = TextView(this).apply {
            text = "ASSISTANT CONSOLE"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(cyan)
            setPadding(0, 10, 0, 8)
        }

        conversation = TextView(this).apply {
            text = "JARVIS is ready. Connect an AI provider in Settings when that feature is added."
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(14, 14, 14, 14)
            setBackgroundColor(panel)
        }

        val scroll = ScrollView(this).apply {
            addView(conversation)
        }

        input = EditText(this).apply {
            hint = "Type a message..."
            setHintTextColor(Color.GRAY)
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            setPadding(14, 10, 14, 10)
            setBackgroundColor(panel)
        }

        val send = Button(this).apply {
            text = "SEND"
            setOnClickListener { sendMessage() }
        }
        val mic = Button(this).apply {
            text = "🎙  VOICE INPUT"
            setOnClickListener { startVoiceInput() }
        }
        val settings = Button(this).apply {
            text = "⚙  SETTINGS"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("JARVIS Settings")
                    .setMessage("AI API connection, secure API-key storage, wake-word listening and background assistant are not connected in this starter build. They will be added in the next development step.")
                    .setPositiveButton("OK", null)
                    .show()
            }
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(status)
        root.addView(orb)
        root.addView(section)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(input, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 14 })
        root.addView(send, fullWidth())
        root.addView(mic, fullWidth())
        root.addView(settings, fullWidth())
        setContentView(root)
    }

    private fun fullWidth() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun thirtyTwo() = 32f

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        conversation.text = "YOU: $message\n\nJARVIS: The dashboard is working, but the AI service is not connected yet."
        input.setText("")
        status.text = "MESSAGE RECEIVED • AI NOT CONNECTED"
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to JARVIS")
        }
        try {
            startActivityForResult(intent, requestVoice)
        } catch (_: Exception) {
            status.text = "VOICE RECOGNITION NOT AVAILABLE ON THIS DEVICE"
        }
    }

    @Deprecated("Deprecated by Android; kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == requestVoice && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                input.setText(spoken)
                conversation.text = "YOU (VOICE): $spoken\n\nPress SEND to submit."
                status.text = "VOICE INPUT RECEIVED"
            }
        }
    }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
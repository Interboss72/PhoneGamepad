package com.phonegamepad.app

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private var sender: Sender? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        showConnect()
    }

    @Suppress("DEPRECATION")
    private fun showConnect() {
        window.decorView.systemUiVisibility = 0
        val prefs = getSharedPreferences("pad", MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }
        val title = TextView(this).apply { text = "Phone Gamepad"; textSize = 22f }
        val ip = EditText(this).apply {
            hint = "IP компьютера"
            setText(prefs.getString("ip", "192.168.0.100"))
            inputType = InputType.TYPE_CLASS_TEXT
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f)
        }
        val port = EditText(this).apply {
            hint = "Порт"
            setText(prefs.getString("port", "5005"))
            inputType = InputType.TYPE_CLASS_NUMBER
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(ip); addView(port)
        }
        val btn = Button(this).apply {
            text = "Подключиться"
            setOnClickListener {
                val h = ip.text.toString().trim()
                val p = port.text.toString().trim()
                prefs.edit().putString("ip", h).putString("port", p).apply()
                startPad(h, p.toIntOrNull() ?: 5005)
            }
        }
        val hint = TextView(this).apply {
            text = "Wi-Fi: введите IP компьютера (его показывает server.py).\n" +
                "USB: включите «Отладку по USB», подключите кабель, на ПК запустите usb.bat, " +
                "здесь введите 127.0.0.1.\nКнопка «Назад» в режиме геймпада — отключиться."
            textSize = 13f
        }
        root.addView(title); root.addView(row); root.addView(btn); root.addView(hint)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    @Suppress("DEPRECATION")
    private fun startPad(host: String, port: Int) {
        val snd = Sender(host, port)
        val pad = GamepadView(this, snd)
        snd.onStatus = { pad.status = it; pad.postInvalidate() }
        sender = snd
        snd.start()
        setContentView(pad)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (sender != null) {
            sender?.stop()
            sender = null
            showConnect()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        sender?.stop()
        super.onDestroy()
    }
}

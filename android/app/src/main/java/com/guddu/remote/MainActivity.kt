package com.guddu.remote

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** GUDDU Remote — sends spoken orders from the phone to JARVIS on the PC. */
class MainActivity : Activity() {

    private lateinit var prefs: android.content.SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = getSharedPreferences("guddu", Context.MODE_PRIVATE)

        val ip = findViewById<EditText>(R.id.ip)
        val port = findViewById<EditText>(R.id.port)
        val pin = findViewById<EditText>(R.id.pin)
        val lang = findViewById<RadioGroup>(R.id.lang)
        val status = findViewById<TextView>(R.id.status)

        ip.setText(prefs.getString("ip", ""))
        port.setText(prefs.getString("port", "8787"))
        pin.setText(prefs.getString("pin", ""))
        when (prefs.getString("lang", "hi-IN")) {
            "bn-BD" -> lang.check(R.id.lang_bn)
            "en-US" -> lang.check(R.id.lang_en)
            else -> lang.check(R.id.lang_hi)
        }

        fun save() {
            prefs.edit()
                .putString("ip", ip.text.toString().trim())
                .putString("port", port.text.toString().trim().ifEmpty { "8787" })
                .putString("pin", pin.text.toString().trim())
                .putString("lang", when (lang.checkedRadioButtonId) {
                    R.id.lang_bn -> "bn-BD"
                    R.id.lang_en -> "en-US"
                    else -> "hi-IN"
                })
                .apply()
        }

        askPermissions()

        findViewById<Button>(R.id.start).setOnClickListener {
            if (ip.text.toString().trim().isEmpty() || pin.text.toString().trim().isEmpty()) {
                Toast.makeText(this, "PC-র IP আর PIN দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
                askPermissions()
                Toast.makeText(this, "মাইকের অনুমতি দিন", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            save()
            val svc = Intent(this, RemoteService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svc) else startService(svc)
            status.text = "চালু — ফোন শুনছে, PC-তে পাঠাচ্ছে"
        }

        findViewById<Button>(R.id.stop).setOnClickListener {
            stopService(Intent(this, RemoteService::class.java))
            status.text = "বন্ধ"
        }

        findViewById<Button>(R.id.test).setOnClickListener {
            save()
            status.text = "টেস্ট পাঠানো হচ্ছে…"
            Net.send(this, "jarvis hello") { ok ->
                runOnUiThread {
                    status.text = if (ok) "✓ PC পেয়েছে! সংযোগ ঠিক আছে।" else "✗ PC-তে পৌঁছায়নি — IP/PIN/একই WiFi দেখুন।"
                }
            }
        }
    }

    private fun askPermissions() {
        val need = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) need.add(Manifest.permission.POST_NOTIFICATIONS)
        if (need.isNotEmpty()) ActivityCompat.requestPermissions(this, need.toTypedArray(), 1)
    }
}

package com.example.hiperlocal

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.random.Random

class MainActivity : Activity() {

    private val roomId = "CINE-SALA3"   // troque para testar outra sala
    private val nick = "anon-" + Random.nextInt(0x10000).toString(16).padStart(4, '0')
    private val permissionRequest = 1

    private lateinit var node: HyperlocalNode
    private lateinit var statusView: TextView
    private lateinit var logView: TextView
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()

        node = HyperlocalNode(applicationContext, roomId, nick).apply {
            onMessage = { from, text -> runOnUiThread { appendLog("$from: $text") } }
            onPeersChanged = { n -> runOnUiThread { statusView.text = "Sala $roomId · $n conectado(s)" } }
            onStatus = { msg -> runOnUiThread { appendLog("[sistema] $msg") } }
        }

        if (hasPermissions()) {
            node.start()
        } else {
            requestPermissions(requiredPermissions(), permissionRequest)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest) {
            if (hasPermissions()) {
                node.start()
            } else {
                appendLog("[sistema] Permissões negadas. Sem elas o app não encontra pessoas.")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::node.isInitialized) node.stop()
    }

    private fun requiredPermissions(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_ADVERTISE,
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        return list.toTypedArray()
    }

    private fun hasPermissions(): Boolean =
        requiredPermissions().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    private fun buildUi() {
        statusView = TextView(this).apply {
            text = "Sala $roomId · iniciando..."
            setTextColor(Color.LTGRAY)
            textSize = 16f
        }

        logView = TextView(this).apply {
            setTextColor(Color.rgb(200, 200, 200))
            textSize = 14f
        }

        val scroll = ScrollView(this).apply {
            addView(logView)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }

        input = EditText(this).apply {
            hint = "Mensagem"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val sendButton = Button(this).apply {
            text = "Enviar"
            setOnClickListener {
                val text = input.text.toString().trim()
                if (text.isNotEmpty()) {
                    node.send(text)
                    appendLog("Você: $text")
                    input.text.clear()
                }
            }
        }

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(input)
            addView(sendButton)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(32, 32, 32, 32)
            addView(statusView)
            addView(scroll)
            addView(inputRow)
        }

        setContentView(root)
    }

    private fun appendLog(line: String) {
        logView.append(line + "\n")
    }
}
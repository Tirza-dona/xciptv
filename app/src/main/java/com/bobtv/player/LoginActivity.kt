package com.bobtv.player

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    private lateinit var serverInp: EditText
    private lateinit var userInp: EditText
    private lateinit var passInp: EditText
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var btn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val saved = SessionStore.load(this)
        if (saved != null) {
            startActivity(Intent(this, BrowseActivity::class.java))
            finish()
            return
        }
        setContentView(R.layout.activity_login)
        serverInp = findViewById(R.id.loginServer)
        userInp = findViewById(R.id.loginUser)
        passInp = findViewById(R.id.loginPass)
        status = findViewById(R.id.loginStatus)
        progress = findViewById(R.id.loginProgress)
        btn = findViewById(R.id.loginBtn)

        btn.setOnClickListener { connect() }
        btn.requestFocus()
    }

    private fun setBusy(busy: Boolean) {
        progress.visibility = if (busy) View.VISIBLE else View.GONE
        btn.isEnabled = !busy
        btn.text = if (busy) "CONECTANDO..." else "CONECTAR"
    }

    private fun connect() {
        val server = normalizeServer(serverInp.text.toString())
        val user = userInp.text.toString().trim()
        val pass = passInp.text.toString()
        if (server.isBlank() || user.isBlank() || pass.isBlank()) {
            status.text = "Preencha servidor, usuário e senha."
            return
        }
        val session = Session(server, user, pass)
        status.text = ""
        setBusy(true)
        Thread {
            var err: String? = null
            try {
                Xtream.validate(session)
            } catch (e: Exception) {
                err = e.message ?: "Não consegui conectar"
            }
            runOnUiThread {
                setBusy(false)
                if (err == null) {
                    SessionStore.save(this, session)
                    startActivity(Intent(this, BrowseActivity::class.java))
                    finish()
                } else {
                    status.text = "Não conectou: $err"
                }
            }
        }.start()
    }
}

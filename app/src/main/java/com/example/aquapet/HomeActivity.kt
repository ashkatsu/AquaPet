package com.example.aquapet

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnHowToPlay = findViewById<Button>(R.id.btnHowToPlay)
        val btnExit = findViewById<Button>(R.id.btnExit)

        // 🎮 Start Game
        btnStart.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // 📘 Show "How to Play" screen
        btnHowToPlay.setOnClickListener {
            val intent = Intent(this, HowToPlayActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        // 🚪 Exit app confirmation
        btnExit.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Exit Game")
                .setMessage("Are you sure you want to exit AquaPet?")
                .setPositiveButton("Yes") { _, _ ->
                    finishAffinity() // closes all activities
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    override fun onBackPressed() {
        // Confirm before exiting app
        AlertDialog.Builder(this)
            .setTitle("Exit Game")
            .setMessage("Do you really want to close AquaPet?")
            .setPositiveButton("Yes") { _, _ ->
                finishAffinity()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

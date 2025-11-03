package com.example.mathproject

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity


class ScoreActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_score)

        val txtScore = findViewById<TextView>(R.id.scoreField)
        val txtTime = findViewById<TextView>(R.id.timeField)

        val pontuacao = intent.getStringExtra("EXTRA_PONTUACAO")
        val tempo = intent.getStringExtra("EXTRA_TEMPO")


        val logPontuacao = pontuacao ?: "00"
        val logTempo = tempo ?: "00:00"

        val btnBack = findViewById<TextView>(R.id.btnLeft)
        btnBack.setOnClickListener {
            finishAffinity()
        }

        val btnRedo = findViewById<TextView>(R.id.btnRedo)
        btnRedo.setOnClickListener {
            val intent = Intent(this, SeriesActivity::class.java)
            startActivity(intent)
        }


        Log.d("tag", "Pontuacao:" + pontuacao+ "tempo" + logTempo)

        txtScore.text = logPontuacao
        txtTime.text = logTempo
    }
}

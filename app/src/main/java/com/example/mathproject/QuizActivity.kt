package com.example.mathproject

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.InputStreamReader
import kotlin.random.Random

class QuizActivity : AppCompatActivity() {

    // Views
    private lateinit var buttonAns1: Button
    private lateinit var buttonAns2: Button
    private lateinit var buttonAns3: Button
    private lateinit var buttonAns4: Button
    private lateinit var txtQuestion: TextView
    private lateinit var txtQuestionNumber: TextView
    private lateinit var timerProgressView: View
    private lateinit var timerTextView: TextView

    // Variáveis de estado do Quiz
    private var pontuacaoTotal: Int = 0
    private var questaoAtualIndex: Int = 0
    private val totalDePerguntasPorQuiz = 10
    private lateinit var perguntasDoQuiz: MutableList<Pergunta>

    // Variáveis de tempo
    private var timer: CountDownTimer? = null
    private var tempoPorQuestao: Long = 0L
    private var tempoRestanteNaResposta: Long = 0L

    // Constantes e dados recebidos
    private lateinit var dificuldade: String
    private lateinit var conteudo: String

    // Armazena as cores e textos base dos botões
    private val coresBaseBotoes = mutableMapOf<Button, Pair<Int, Int>>() // Pair<BackgroundColor, TextColor>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quiz)

        bindViews()
        definirCoresBaseBotoes()

        dificuldade = intent.getStringExtra("EXTRA_DIFICULDADE") ?: "Fácil"
        conteudo = intent.getStringExtra("EXTRA_CONTEUDO") ?: "NÃO DEFINIDO"
        val serie = intent.getStringExtra("EXTRA_SERIE") ?: "NÃO DEFINIDO"

        tempoPorQuestao = when (dificuldade) {
            "Médio" -> 20000L
            "Difícil" -> 10000L
            else -> 30000L
        }

        if (!carregarEPrepararPerguntas()) {
            Toast.makeText(this, "Erro ao carregar as perguntas.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupClickListeners()
        mostrarProximaQuestao()

        findViewById<Button>(R.id.ga_btnBack).setOnClickListener {
            val intent = Intent(this, DifficultyActivity::class.java).apply {
                putExtra("EXTRA_SERIE", serie)
                putExtra("EXTRA_CONTEUDO", conteudo)
            }
            startActivity(intent)
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        timer?.cancel()
    }

    private fun bindViews() {
        buttonAns1 = findViewById(R.id.buttonAns1)
        buttonAns2 = findViewById(R.id.buttonAns2)
        buttonAns3 = findViewById(R.id.buttonAns3)
        buttonAns4 = findViewById(R.id.buttonAns4)
        txtQuestion = findViewById(R.id.textViewQuestionContent)
        txtQuestionNumber = findViewById(R.id.textViewQuestionNumber)
        timerProgressView = findViewById(R.id.timerProgress)
        timerTextView = findViewById(R.id.textViewTimer)
    }

    private fun definirCoresBaseBotoes() {
        coresBaseBotoes[buttonAns1] = Pair(Color.RED, Color.BLACK)
        coresBaseBotoes[buttonAns2] = Pair(Color.YELLOW, Color.parseColor("#333333"))
        coresBaseBotoes[buttonAns3] = Pair(Color.GREEN, Color.BLACK)
        coresBaseBotoes[buttonAns4] = Pair(Color.BLUE, Color.BLACK)
    }

    private fun setupClickListeners() {
        val answerButtons = listOf(buttonAns1, buttonAns2, buttonAns3, buttonAns4)
        answerButtons.forEach { button ->
            button.setOnClickListener {
                onAnswerSelected(button)
            }
        }
    }

    private fun carregarEPrepararPerguntas(): Boolean {
        try {
            val inputStream = assets.open("perguntas_quiz.json")
            val type = object : TypeToken<QuizData>() {}.type
            val quizData: QuizData = Gson().fromJson(InputStreamReader(inputStream), type)

            val perguntasDaCategoria = quizData[conteudo]?.perguntas ?: return false
            if (perguntasDaCategoria.size < totalDePerguntasPorQuiz) {
                Log.w("QuizActivity", "A categoria '$conteudo' tem menos de 10 perguntas.")
            }

            // Usa as perguntas do JSON sem modificação dinâmica
            perguntasDoQuiz = perguntasDaCategoria.shuffled().take(totalDePerguntasPorQuiz).toMutableList()

            return perguntasDoQuiz.isNotEmpty()
        } catch (e: Exception) {
            e.printStackTrace()
            return false
        }
    }

    private fun mostrarProximaQuestao() {
        if (questaoAtualIndex < perguntasDoQuiz.size) {
            resetarBotoes()
            val pergunta = perguntasDoQuiz[questaoAtualIndex]

            // DEBUG
            Log.d("QuizDebug", "=== QUESTÃO ${questaoAtualIndex + 1} ===")
            Log.d("QuizDebug", "Pergunta: ${pergunta.pergunta}")
            Log.d("QuizDebug", "Resposta correta: ${pergunta.resposta}")
            Log.d("QuizDebug", "Todas opções: ${pergunta.opcoes}")

            txtQuestion.text = pergunta.pergunta
            txtQuestionNumber.text = "Questão ${questaoAtualIndex + 1}/${perguntasDoQuiz.size}"

            // Verifica se as opções estão na ordem correta
            val opcoesEmbaralhadas = pergunta.opcoes.shuffled()

            buttonAns1.text = opcoesEmbaralhadas[0]
            buttonAns2.text = opcoesEmbaralhadas[1]
            buttonAns3.text = opcoesEmbaralhadas[2]
            buttonAns4.text = opcoesEmbaralhadas[3]

            // Verificação de segurança
            val respostaEstaPresente = opcoesEmbaralhadas.contains(pergunta.resposta)
            Log.d("QuizDebug", "Resposta está presente nas opções: $respostaEstaPresente")

            if (!respostaEstaPresente) {
                Log.e("QuizDebug", "ERRO: Resposta correta não está nas opções!")
                // Corrige substituindo uma opção aleatória pela resposta correta
                val indexAleatorio = Random.nextInt(4)
                when (indexAleatorio) {
                    0 -> buttonAns1.text = pergunta.resposta
                    1 -> buttonAns2.text = pergunta.resposta
                    2 -> buttonAns3.text = pergunta.resposta
                    3 -> buttonAns4.text = pergunta.resposta
                }
            }

            iniciarTimerQuestao()
        } else {
            finalizarQuiz()
        }
    }

    private fun onAnswerSelected(button: Button) {
        timer?.cancel()
        desativarBotoes()

        val pergunta = perguntasDoQuiz[questaoAtualIndex]
        val respostaCorreta = pergunta.resposta
        val respostaSelecionada = button.text.toString()

        val corCerta = Color.parseColor("#90EE90") // Verde claro
        val corErrada = Color.parseColor("#F08080") // Vermelho claro
        val botoes = listOf(buttonAns1, buttonAns2, buttonAns3, buttonAns4) // CORRIGIDO AQUI

        // Encontra o botão da resposta correta
        val botaoCorreto = botoes.find { it.text.toString() == respostaCorreta }

        Log.d("QuizDebug", "Resposta selecionada: $respostaSelecionada")
        Log.d("QuizDebug", "Resposta correta: $respostaCorreta")
        Log.d("QuizDebug", "São iguais: ${respostaSelecionada == respostaCorreta}")

        if (respostaSelecionada == respostaCorreta) {
            val pontosBase = pergunta.pontos
            val bonusTempo = (tempoRestanteNaResposta.toFloat() / tempoPorQuestao.toFloat() * 50).toInt()
            pontuacaoTotal += pontosBase + bonusTempo

            button.setBackgroundColor(corCerta)
            button.text = "✓  $respostaSelecionada"
            Log.d("QuizDebug", "RESPOSTA CORRETA! Pontos: $pontosBase + $bonusTempo")
        } else {
            button.setBackgroundColor(corErrada)
            button.text = "✗  $respostaSelecionada"
            Log.d("QuizDebug", "RESPOSTA ERRADA! Selecionada: $respostaSelecionada, Correta: $respostaCorreta")

            botaoCorreto?.let {
                it.setBackgroundColor(corCerta)
                if (it != button) {
                    it.text = "✓  ${it.text}"
                }
            }
        }

        Handler(Looper.getMainLooper()).postDelayed({
            questaoAtualIndex++
            mostrarProximaQuestao()
        }, 2000)
    }

    private fun iniciarTimerQuestao() {
        val startColor = Color.parseColor("#7ACA6F")
        val endColor = Color.parseColor("#FF0000")

        timer = object : CountDownTimer(tempoPorQuestao, 50) {
            override fun onTick(millisUntilFinished: Long) {
                tempoRestanteNaResposta = millisUntilFinished
                val seconds = (millisUntilFinished + 999) / 1000
                timerTextView.text = String.format("%02d", seconds)
                val progress = millisUntilFinished.toFloat() / tempoPorQuestao
                timerProgressView.scaleX = progress
                timerProgressView.setBackgroundColor(interpolateColor(startColor, endColor, 1 - progress))
            }

            override fun onFinish() {
                tempoRestanteNaResposta = 0
                timerTextView.text = "00"
                timerProgressView.scaleX = 0f
                marcarTempoEsgotado()
            }
        }.start()
    }

    private fun marcarTempoEsgotado() {
        desativarBotoes()
        val pergunta = perguntasDoQuiz[questaoAtualIndex]
        val corTempoEsgotado = Color.parseColor("#FFA500")

        val botoes = listOf(buttonAns1, buttonAns2, buttonAns3, buttonAns4)
        botoes.find { it.text.toString() == pergunta.resposta }?.let {
            it.setBackgroundColor(corTempoEsgotado)
            it.text = "✓  ${it.text}"
        }

        Handler(Looper.getMainLooper()).postDelayed({
            questaoAtualIndex++
            mostrarProximaQuestao()
        }, 2000)
    }

    private fun finalizarQuiz() {
        val intent = Intent(this, ScoreActivity::class.java).apply {
            putExtra("EXTRA_PONTUACAO", pontuacaoTotal.toString())
        }
        startActivity(intent)
        finish()
    }

    private fun desativarBotoes() {
        buttonAns1.isEnabled = false
        buttonAns2.isEnabled = false
        buttonAns3.isEnabled = false
        buttonAns4.isEnabled = false
    }

    private fun resetarBotoes() {
        coresBaseBotoes.forEach { (button, colors) ->
            button.isEnabled = true
            button.setBackgroundColor(colors.first)
            button.setTextColor(colors.second)
            val textoOriginal = button.text.toString().replace(Regex("[✓✗]  "), "")
            button.text = textoOriginal
        }
    }

    private fun interpolateColor(startColor: Int, endColor: Int, fraction: Float): Int {
        val startA = Color.alpha(startColor)
        val startR = Color.red(startColor)
        val startG = Color.green(startColor)
        val startB = Color.blue(startColor)
        val endA = Color.alpha(endColor)
        val endR = Color.red(endColor)
        val endG = Color.green(endColor)
        val endB = Color.blue(endColor)
        val a = (startA + fraction * (endA - startA)).toInt()
        val r = (startR + fraction * (endR - startR)).toInt()
        val g = (startG + fraction * (endG - startG)).toInt()
        val b = (startB + fraction * (endB - startB)).toInt()
        return Color.argb(a, r, g, b)
    }
}

// Data classes permanecem as mesmas
data class Pergunta(
    val id: Int,
    val pergunta: String,
    val pontos: Int,
    val opcoes: List<String>,
    val resposta: String
)

data class Categoria(
    val perguntas: List<Pergunta>
)

typealias QuizData = Map<String, Categoria>
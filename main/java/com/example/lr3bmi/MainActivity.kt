package com.example.lr3bmi

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import kotlin.math.pow

class MainActivity : Activity() {

    private lateinit var heightEditText: EditText
    private lateinit var weightEditText: EditText
    private lateinit var resultTextView: TextView
    private lateinit var graphView: BmiGraphView

    private val bmiHistory = mutableListOf<Float>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        loadHistory()

        val titleTextView = TextView(this)
        titleTextView.text = "ЛР3 №24: Мониторинг веса и ИМТ"
        titleTextView.textSize = 22f

        heightEditText = EditText(this)
        heightEditText.hint = "Рост, см"
        heightEditText.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL

        weightEditText = EditText(this)
        weightEditText.hint = "Вес, кг"
        weightEditText.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL

        val calculateButton = Button(this)
        calculateButton.text = "Рассчитать ИМТ"
        calculateButton.setOnClickListener {
            calculateBmi()
        }

        resultTextView = TextView(this)
        resultTextView.textSize = 20f
        resultTextView.text = "Введите рост и вес"

        graphView = BmiGraphView(this)
        graphView.values = bmiHistory

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(32, 32, 32, 32)
        layout.addView(titleTextView)
        layout.addView(heightEditText)
        layout.addView(weightEditText)
        layout.addView(calculateButton)
        layout.addView(resultTextView)
        layout.addView(
            graphView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(layout)
    }

    private fun calculateBmi() {
        val heightCm = heightEditText.text.toString().replace(',', '.').toDoubleOrNull()
        val weightKg = weightEditText.text.toString().replace(',', '.').toDoubleOrNull()

        if (heightCm == null || weightKg == null || heightCm <= 0.0 || weightKg <= 0.0) {
            Toast.makeText(this, "Введите корректные данные", Toast.LENGTH_SHORT).show()
            return
        }

        val heightMeters = heightCm / 100.0
        val bmi = weightKg / heightMeters.pow(2.0)

        val category = when {
            bmi < 18.5 -> "Недостаточный вес"
            bmi < 25.0 -> "Норма"
            bmi < 30.0 -> "Избыточный вес"
            else -> "Ожирение"
        }

        resultTextView.text = "ИМТ: %.1f\nКатегория: %s".format(bmi, category)

        bmiHistory.add(bmi.toFloat())
        saveHistory()

        graphView.values = bmiHistory
        graphView.invalidate()
    }

    private fun loadHistory() {
        bmiHistory.clear()

        val savedText = getSharedPreferences("bmi_storage", MODE_PRIVATE)
            .getString("history", "")
            .orEmpty()

        val savedValues = savedText
            .split(",")
            .mapNotNull { it.toFloatOrNull() }

        bmiHistory.addAll(savedValues)
    }

    private fun saveHistory() {
        val text = bmiHistory.joinToString(",")
        getSharedPreferences("bmi_storage", MODE_PRIVATE)
            .edit()
            .putString("history", text)
            .apply()
    }

    private class BmiGraphView(context: Context) : View(context) {

        var values: List<Float> = emptyList()

        private val paint = Paint().apply {
            isAntiAlias = true
            strokeWidth = 5f
            textSize = 34f
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            val widthFloat = width.toFloat()
            val heightFloat = height.toFloat()

            canvas.drawText("История ИМТ", 20f, 45f, paint)

            if (values.isEmpty()) {
                canvas.drawText("Пока нет данных", 20f, 95f, paint)
                return
            }

            val left = 40f
            val top = 80f
            val right = widthFloat - 40f
            val bottom = heightFloat - 40f

            paint.style = Paint.Style.STROKE
            canvas.drawRect(left, top, right, bottom, paint)

            if (values.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle((left + right) / 2f, (top + bottom) / 2f, 12f, paint)
                return
            }

            val minValue = (values.minOrNull() ?: 15f) - 2f
            val maxValue = (values.maxOrNull() ?: 35f) + 2f
            val range = (maxValue - minValue).coerceAtLeast(1f)

            for (index in 1 until values.size) {
                val previousX = left + (right - left) * (index - 1) / (values.size - 1)
                val currentX = left + (right - left) * index / (values.size - 1)

                val previousY = bottom - (bottom - top) * (values[index - 1] - minValue) / range
                val currentY = bottom - (bottom - top) * (values[index] - minValue) / range

                canvas.drawLine(previousX, previousY, currentX, currentY, paint)
            }
        }
    }
}

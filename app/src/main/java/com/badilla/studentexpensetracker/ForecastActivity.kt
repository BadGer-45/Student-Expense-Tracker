package com.badilla.studentexpensetracker

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import java.util.Calendar
import kotlin.math.abs

class ForecastActivity : AppCompatActivity() {

    private lateinit var forecastText: TextView
    private lateinit var warningText: TextView
    private lateinit var detailText: TextView
    private lateinit var lineChart: LineChart
    private lateinit var closeBtn: ImageButton
    private lateinit var timeSpinner: Spinner

    private var allTransactions: List<Transaction> = listOf()
    private var transactions: List<Transaction> = listOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forecast)

        forecastText = findViewById(R.id.forecastText)
        warningText = findViewById(R.id.warningText)
        detailText = findViewById(R.id.detailText)
        lineChart = findViewById(R.id.lineChart)
        closeBtn = findViewById(R.id.closeBtn)
        timeSpinner = findViewById(R.id.timeSpinner)

        @Suppress("UNCHECKED_CAST")
        allTransactions = intent.getSerializableExtra("transactions") as? ArrayList<Transaction> ?: arrayListOf()

        closeBtn.setOnClickListener {
            finish()
        }

        setupTimeSpinner()
    }

    private fun setupTimeSpinner() {
        val timeOptions = arrayOf(
            "All Time",
            "Today",
            "This Week",
            "This Month"
        )

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            timeOptions
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent) as TextView
                view.setTextColor(
                    if (position == 0) getColor(R.color.light_gray)
                    else getColor(R.color.black)
                )
                return view
            }
        }

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        timeSpinner.adapter = adapter

        timeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyTimeFilter(timeOptions[position])
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun applyTimeFilter(selectedTime: String) {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()

        transactions = when (selectedTime) {
            "Today" -> {
                calendar.timeInMillis = now
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val start = calendar.timeInMillis
                allTransactions.filter { it.date in start..now }
            }

            "This Week" -> {
                calendar.timeInMillis = now
                calendar.add(Calendar.DAY_OF_YEAR, -7)
                val start = calendar.timeInMillis
                allTransactions.filter { it.date in start..now }
            }

            "This Month" -> {
                calendar.timeInMillis = now
                calendar.set(Calendar.DAY_OF_MONTH, 1)
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val start = calendar.timeInMillis
                allTransactions.filter { it.date in start..now }
            }

            else -> allTransactions
        }

        updateForecast(selectedTime)
    }

    private fun updateForecast(selectedTime: String) {
        val expenseTransactions = transactions.filter { it.amount < 0 }
        val expenseValues = expenseTransactions.map { abs(it.amount) }
        val budgetAmount = transactions.filter { it.amount > 0 }.sumOf { it.amount }

        if (expenseValues.size < 3) {
            forecastText.text = "Not enough data"
            warningText.text = ""
            detailText.text = "Add more expense transactions for this time period to generate a forecast."
            lineChart.clear()
            return
        }

        val predicted = SES.forecast(expenseValues, 0.3)

        forecastText.text = when (selectedTime) {
            "Today" -> "Predicted next expense today: ₱ %.2f".format(predicted)
            "This Week" -> "Predicted next expense this week: ₱ %.2f".format(predicted)
            "This Month" -> "Predicted next expense this month: ₱ %.2f".format(predicted)
            else -> "Predicted next expense: ₱ %.2f".format(predicted)
        }

        warningText.text = when {
            predicted > budgetAmount -> "⚠ Possible overspending"
            predicted > budgetAmount * 0.8 -> "⚠ Approaching budget limit"
            else -> ""
        }

        val average = expenseValues.average()
        val highest = expenseValues.maxOrNull() ?: 0.0

        detailText.text =
            "Filtered expense records: ${expenseValues.size}\n" +
                    "Average expense: ₱ %.2f\n".format(average) +
                    "Highest expense: ₱ %.2f".format(highest)

        setupChart(expenseValues)
    }

    private fun setupChart(expenses: List<Double>) {
        val entries = expenses.mapIndexed { index, value ->
            Entry(index.toFloat(), value.toFloat())
        }

        val dataSet = LineDataSet(entries, "Expenses")
        dataSet.color = getColor(R.color.red)
        dataSet.setCircleColor(getColor(R.color.red))
        dataSet.valueTextSize = 10f

        val forecastValue = SES.forecast(expenses, 0.3).toFloat()
        val forecastEntry = Entry(expenses.size.toFloat(), forecastValue)

        val forecastSet = LineDataSet(
            listOf(entries.last(), forecastEntry),
            "Forecast"
        )
        forecastSet.color = getColor(R.color.green)
        forecastSet.setCircleColor(getColor(R.color.green))
        forecastSet.enableDashedLine(10f, 5f, 0f)
        forecastSet.valueTextSize = 10f

        lineChart.data = LineData(dataSet, forecastSet)
        lineChart.description.isEnabled = false
        lineChart.invalidate()
    }
}
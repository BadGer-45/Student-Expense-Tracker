package com.badilla.studentexpensetracker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.Serializable
import java.util.Calendar
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet

class MainActivity : AppCompatActivity() {

    private lateinit var deletedTransaction: Transaction
    private var transactions: List<Transaction> = listOf()
    private var allTransactions: List<Transaction> = listOf()

    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var db: AppDatabase

    private lateinit var balance: TextView
    private lateinit var budget: TextView
    private lateinit var expense: TextView
    private lateinit var forecast: TextView
    private lateinit var warningText: TextView
    private lateinit var addBtn: FloatingActionButton
    private lateinit var lineChart: LineChart
    private lateinit var categorySpinner: Spinner
    private lateinit var timeSpinner: Spinner
    private lateinit var dailySummary: TextView
    private lateinit var weeklySummary: TextView
    private lateinit var viewForecastBtn: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        balance = findViewById(R.id.balance)
        budget = findViewById(R.id.budget)
        expense = findViewById(R.id.expense)
        forecast = findViewById(R.id.forecast)
        warningText = findViewById(R.id.warningText)
        dailySummary = findViewById(R.id.dailySummary)
        weeklySummary = findViewById(R.id.weeklySummary)

        addBtn = findViewById(R.id.addBtn)
        lineChart = findViewById(R.id.lineChart)
        categorySpinner = findViewById(R.id.filterSpinner)
        timeSpinner = findViewById(R.id.timeFilterSpinner)

        db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "transactions"
        )
            .fallbackToDestructiveMigration()
            .build()

//       insertRealisticStudentDataWithBudget()

        val viewAllBtn = findViewById<ImageButton>(R.id.viewAllBtn)

        viewForecastBtn = findViewById(R.id.viewForecastBtn)
        viewForecastBtn.setOnClickListener {
            openForecastDetails()
        }

        viewAllBtn.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerview)
        transactionAdapter = TransactionAdapter(transactions) { transaction ->
            val intent = Intent(this, DetailedActivity::class.java)
            intent.putExtra("transaction", transaction as Serializable)
            startActivity(intent)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = transactionAdapter

        val itemTouchHelper = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                deleteTransaction(transactions[viewHolder.adapterPosition])
            }
        }

        ItemTouchHelper(itemTouchHelper).attachToRecyclerView(recyclerView)

        addBtn.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
        }

        setupFilters()
    }

    private fun setupFilters() {
        val categoryOptions = arrayOf(
            "All Categories",
            "Food",
            "Transportation",
            "School",
            "Bills",
            "Personal",
            "Entertainment",
            "Savings",
            "Other",
            "Budget"
        )

        val timeOptions = arrayOf(
            "All Time",
            "Today",
            "This Week",
            "This Month"
        )

        val categoryAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            categoryOptions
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
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = categoryAdapter

        val timeAdapter = object : ArrayAdapter<String>(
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
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        timeSpinner.adapter = timeAdapter

        categorySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        timeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                applyFilters()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun fetchAll() {
        GlobalScope.launch {
            val list = db.transactionDao().getAll()
            runOnUiThread {
                allTransactions = list
                applyFilters()
            }
        }
    }

    private fun applyFilters() {
        val selectedCategory = categorySpinner.selectedItem?.toString() ?: "All Categories"
        val selectedTime = timeSpinner.selectedItem?.toString() ?: "All Time"

        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()

        val filteredByTime = when (selectedTime) {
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

        transactions = if (selectedCategory == "All Categories") {
            filteredByTime
        } else {
            filteredByTime.filter { it.category == selectedCategory }
        }

        transactionAdapter.setData(transactions)
        updateDashboard(selectedTime)
        setupChart()
    }

    private fun updateDashboard(selectedTime: String) {
        val expenseAmount = transactions.filter { it.amount < 0 }.sumOf { it.amount }
        val budgetAmount = transactions.filter { it.amount > 0 }.sumOf { it.amount }
        val totalAmount = budgetAmount + expenseAmount

        balance.text = "₱ %.2f".format(totalAmount)
        budget.text = "₱ %.2f".format(budgetAmount)
        expense.text = "₱ %.2f".format(kotlin.math.abs(expenseAmount))

        dailySummary.text = getDailyCategorySummary()
        weeklySummary.text = getWeeklyCategorySummary()

        val expenseList = transactions
            .filter { it.amount < 0 }
            .map { kotlin.math.abs(it.amount) }

        if (expenseList.size < 3) {
            forecast.text = "Not enough data"
            warningText.text = ""
        } else {
            val predicted = SES.forecast(expenseList, 0.3)

            forecast.text = when (selectedTime) {
                "Today" -> "Predicted next expense today: ₱ %.2f".format(predicted)
                "This Week" -> "Predicted next expense this week: ₱ %.2f".format(predicted)
                "This Month" -> "Predicted next expense this month: ₱ %.2f".format(predicted)
                else -> "Predicted next expense: ₱ %.2f".format(predicted)
            }

            val totalSpent = expenseList.sum()

            warningText.text = when {
                totalSpent + predicted > budgetAmount -> "⚠ Possible overspending"
                totalSpent + predicted > budgetAmount * 0.8 -> "⚠ Approaching budget limit"
                else -> ""
            }
        }
    }

    private fun setupChart() {
        val entries = transactions
            .filter { it.amount < 0 }
            .mapIndexed { index, t ->
                Entry(index.toFloat(), kotlin.math.abs(t.amount).toFloat())
            }

        if (entries.isEmpty()) {
            lineChart.clear()
            return
        }

        val dataSet = LineDataSet(entries, "Expenses")
        dataSet.color = getColor(R.color.red)
        dataSet.setCircleColor(getColor(R.color.red))

        val raw = transactions
            .filter { it.amount < 0 }
            .map { kotlin.math.abs(it.amount) }

        if (raw.size >= 2) {
            val forecastValue = SES.forecast(raw, 0.3).toFloat()
            val forecastEntry = Entry(raw.size.toFloat(), forecastValue)

            val forecastSet = LineDataSet(listOf(entries.last(), forecastEntry), "Forecast")
            forecastSet.color = getColor(R.color.green)
            forecastSet.setCircleColor(getColor(R.color.green))
            forecastSet.enableDashedLine(10f, 5f, 0f)

            lineChart.data = LineData(dataSet, forecastSet)
        } else {
            lineChart.data = LineData(dataSet)
        }

        lineChart.description.isEnabled = false
        lineChart.invalidate()
    }

    private fun deleteTransaction(transaction: Transaction) {
        deletedTransaction = transaction

        GlobalScope.launch {
            db.transactionDao().delete(transaction)
            runOnUiThread {
                fetchAll()
                Snackbar.make(findViewById(R.id.main), "Deleted", Snackbar.LENGTH_LONG)
                    .setAction("Undo") {
                        GlobalScope.launch {
                            db.transactionDao().insertAll(deletedTransaction)
                            runOnUiThread { fetchAll() }
                        }
                    }
                    .show()
            }
        }
    }

    private fun getDailyCategorySummary(): String {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val startOfDay = calendar.timeInMillis
        val endOfDay = System.currentTimeMillis()

        val dailyExpenses = allTransactions.filter {
            it.amount < 0 && it.date in startOfDay..endOfDay
        }

        if (dailyExpenses.isEmpty()) {
            return "Today: No expense data"
        }

        val grouped = dailyExpenses
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { kotlin.math.abs(it.amount) } }

        val topCategory = grouped.maxByOrNull { it.value }

        return if (topCategory != null) {
            "Today: most spending was on ${topCategory.key}"
        } else {
            "Today: No expense data"
        }
    }

    private fun getWeeklyCategorySummary(): String {
        val calendar = Calendar.getInstance()
        val endOfWeek = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        val startOfWeek = calendar.timeInMillis

        val weeklyExpenses = allTransactions.filter {
            it.amount < 0 && it.date in startOfWeek..endOfWeek
        }

        if (weeklyExpenses.isEmpty()) {
            return "This week: No expense data"
        }

        val grouped = weeklyExpenses
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { kotlin.math.abs(it.amount) } }

        val topCategory = grouped.maxByOrNull { it.value }

        return if (topCategory != null) {
            "This week: most spending was on ${topCategory.key}"
        } else {
            "This week: No expense data"
        }
    }

    private fun openForecastDetails() {
        val intent = Intent(this, ForecastActivity::class.java)
        intent.putExtra("transactions", ArrayList(allTransactions))
        startActivity(intent)
    }

    private fun insertRealisticStudentDataWithBudget() {
        Thread {

            // Prevent duplicate data
            if (db.transactionDao().getAll().isNotEmpty()) return@Thread

            val calendar = java.util.Calendar.getInstance()

            // 🔵 Go back 60 days
            calendar.add(java.util.Calendar.DAY_OF_MONTH, -60)

            // 🔵 Adjust to Monday
            while (calendar.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.MONDAY) {
                calendar.add(java.util.Calendar.DAY_OF_MONTH, -1)
            }

            for (day in 1..60) {

                val dayExpenses = mutableListOf<Transaction>()
                val dayOfWeek = calendar.get(java.util.Calendar.DAY_OF_WEEK)

                val isWeekend = (dayOfWeek == java.util.Calendar.SATURDAY ||
                        dayOfWeek == java.util.Calendar.SUNDAY)

                // 🟢 Weekly budget FIRST (every Monday)
                if (dayOfWeek == java.util.Calendar.MONDAY) {
                    dayExpenses.add(
                        Transaction(
                            0,
                            "Weekly Budget",
                            500.0, // positive
                            "Weekly allowance",
                            "Budget",
                            calendar.timeInMillis
                        )
                    )
                }

                // ❌ Skip weekends entirely
                if (!isWeekend) {

                    // 🚍 Daily commute
                    dayExpenses.add(
                        Transaction(0, "Fare to School", -25.0, "Transport", "Transport", calendar.timeInMillis)
                    )

                    // 🍔 Food (₱10–₱30)
                    val food = (10..30).random().toDouble()
                    dayExpenses.add(
                        Transaction(0, "Street Food", -food, "Food", "Food", calendar.timeInMillis)
                    )

                    // 🥤 Occasional drink
                    if ((1..3).random() == 1) {
                        dayExpenses.add(
                            Transaction(0, "Buko Juice", -10.0, "Drink", "Drink", calendar.timeInMillis)
                        )
                    }

                    // 🍟 Occasional fast food (weekday only)
                    if ((1..6).random() == 1) {
                        val fastFood = (100..200).random().toDouble()
                        val store = listOf("Jollibee", "McDo", "Chowking").random()

                        dayExpenses.add(
                            Transaction(0, store, -fastFood, "Fast Food Meal", "Food", calendar.timeInMillis)
                        )
                    }

                    // 🚍 Fare home (last)
                    dayExpenses.add(
                        Transaction(0, "Fare to Home", -25.0, "Transport", "Transport", calendar.timeInMillis)
                    )
                }

                // 📶 Monthly load (still allowed even if weekday-only dataset)
                if (day % 30 == 0) {
                    dayExpenses.add(
                        Transaction(0, "Mobile Data Load", -100.0, "Load", "Load", calendar.timeInMillis)
                    )
                }

                // 🔵 Insert if not empty
                if (dayExpenses.isNotEmpty()) {
                    db.transactionDao().insertAll(*dayExpenses.toTypedArray())
                }

                // 🔵 Move to next day (IMPORTANT: at the end)
                calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
            }

            runOnUiThread {
                fetchAll()
            }

        }.start()
    }

    override fun onResume() {
        super.onResume()
        fetchAll()
    }
}
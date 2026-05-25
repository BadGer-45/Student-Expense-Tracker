package com.badilla.studentexpensetracker

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.room.Room
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.io.Serializable
import java.util.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase
    private lateinit var adapter: TransactionAdapter

    private var allTransactions: List<Transaction> = listOf()
    private var transactions: List<Transaction> = listOf()

    private lateinit var recyclerView: RecyclerView
    private lateinit var categorySpinner: Spinner
    private lateinit var timeSpinner: Spinner
    private lateinit var emptyState: TextView
    private lateinit var closeBtn: ImageButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        recyclerView = findViewById(R.id.historyRecyclerView)
        categorySpinner = findViewById(R.id.categorySpinner)
        timeSpinner = findViewById(R.id.timeSpinner)
        emptyState = findViewById(R.id.emptyState)
        closeBtn = findViewById(R.id.closeBtn)


        db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "transactions"
        )
            .fallbackToDestructiveMigration()
            .build()

        closeBtn.setOnClickListener {
            finish()
        }

        adapter = TransactionAdapter(transactions) { transaction ->
            val intent = Intent(this, DetailedActivity::class.java)
            intent.putExtra("transaction", transaction as Serializable)
            startActivity(intent)
        }

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        setupFilters()
    }

    private fun setupFilters() {
        val categories = arrayOf(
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

        val times = arrayOf(
            "All Time",
            "Today",
            "This Week",
            "This Month"
        )

        categorySpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_item, categories)

        timeSpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_item, times)

        categorySpinner.onItemSelectedListener = listener
        timeSpinner.onItemSelectedListener = listener
    }

    private val listener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(
            parent: AdapterView<*>?,
            view: View?,
            position: Int,
            id: Long
        ) {
            applyFilters()
        }

        override fun onNothingSelected(parent: AdapterView<*>?) {}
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
        val category = categorySpinner.selectedItem.toString()
        val time = timeSpinner.selectedItem.toString()

        val cal = Calendar.getInstance()

        val filteredTime = when (time) {
            "Today" -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                allTransactions.filter { it.date >= cal.timeInMillis }
            }

            "This Week" -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                allTransactions.filter { it.date >= cal.timeInMillis }
            }

            "This Month" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                allTransactions.filter { it.date >= cal.timeInMillis }
            }

            else -> allTransactions
        }

        transactions = if (category == "All Categories") {
            filteredTime
        } else {
            filteredTime.filter { it.category == category }
        }

        adapter.setData(transactions)
        emptyState.visibility = if (transactions.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onResume() {
        super.onResume()
        fetchAll()
    }
}
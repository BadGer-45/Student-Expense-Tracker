package com.badilla.studentexpensetracker

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.room.Room
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlin.math.abs

class DetailedActivity : AppCompatActivity() {

    private lateinit var transaction: Transaction

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detailed)

        val updateBtn = findViewById<Button>(R.id.updateBtn)
        val deleteBtn = findViewById<Button>(R.id.deleteBtn)
        val labelInput = findViewById<TextInputEditText>(R.id.labelInput)
        val labelLayout = findViewById<TextInputLayout>(R.id.labelLayout)
        val amountInput = findViewById<TextInputEditText>(R.id.amountInput)
        val amountLayout = findViewById<TextInputLayout>(R.id.amountLayout)
        val descriptionInput = findViewById<TextInputEditText>(R.id.descriptionInput)
        val closeBtn = findViewById<ImageButton>(R.id.closeBtn)

        val typeSpinner = findViewById<Spinner>(R.id.typeSpinner)
        val categorySpinner = findViewById<Spinner>(R.id.categorySpinner)
        val categoryContainer = findViewById<LinearLayout>(R.id.categoryContainer)
        val dateText = findViewById<TextView>(R.id.dateText)
        val rootView = findViewById<View>(R.id.rootView)

        transaction = intent.getSerializableExtra("transaction") as Transaction

        val types = arrayOf("Select Type", "Budget", "Expense")
        val categories = arrayOf(
            "Select Category",
            "Food",
            "Transportation",
            "School",
            "Bills",
            "Personal",
            "Entertainment",
            "Savings",
            "Other"
        )

        val typeAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            types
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
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        typeSpinner.adapter = typeAdapter

        val categoryAdapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            categories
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

        val sdf = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
        val formattedDate = sdf.format(java.util.Date(transaction.date))
        dateText.text = "Date: $formattedDate"

        labelInput.setText(transaction.label)
        amountInput.setText(abs(transaction.amount).toString())
        descriptionInput.setText(transaction.description)

        val initialType = if (transaction.amount >= 0) "Budget" else "Expense"
        typeSpinner.setSelection(types.indexOf(initialType))

        if (initialType == "Expense") {
            categoryContainer.visibility = View.VISIBLE
            val index = categories.indexOf(transaction.category)
            if (index >= 0) {
                categorySpinner.setSelection(index)
            }
        } else {
            categoryContainer.visibility = View.GONE
        }

        typeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                val selectedType = types[position]
                categoryContainer.visibility =
                    if (selectedType == "Expense") View.VISIBLE else View.GONE

                updateBtn.visibility = View.VISIBLE
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        labelInput.addTextChangedListener {
            updateBtn.visibility = View.VISIBLE
            if (!it.isNullOrEmpty()) {
                labelLayout.error = null
            }
        }

        amountInput.addTextChangedListener {
            updateBtn.visibility = View.VISIBLE
            if (!it.isNullOrEmpty()) {
                amountLayout.error = null
            }
        }

        descriptionInput.addTextChangedListener {
            updateBtn.visibility = View.VISIBLE
        }

        updateBtn.setOnClickListener {
            val label = labelInput.text.toString().trim()
            val rawAmount = amountInput.text.toString().toDoubleOrNull()
            val description = descriptionInput.text.toString().trim()
            val selectedType = typeSpinner.selectedItem.toString()
            val selectedCategory = categorySpinner.selectedItem.toString()

            labelLayout.error = null
            amountLayout.error = null

            if (label.isEmpty()) {
                labelLayout.error = "Please enter a valid label"
                return@setOnClickListener
            }

            if (rawAmount == null || rawAmount <= 0) {
                amountLayout.error = "Please enter a valid amount"
                return@setOnClickListener
            }

            if (selectedType == "Select Type") {
                labelLayout.error = "Please select a type"
                return@setOnClickListener
            }

            if (selectedType == "Expense" && selectedCategory == "Select Category") {
                amountLayout.error = "Please select a category"
                return@setOnClickListener
            }

            val finalAmount =
                if (selectedType == "Expense") -abs(rawAmount)
                else abs(rawAmount)

            val finalCategory =
                if (selectedType == "Expense") selectedCategory
                else "Budget"

            val updatedTransaction = Transaction(
                id = transaction.id,
                label = label,
                amount = finalAmount,
                description = description,
                category = finalCategory,
                date = transaction.date
            )

            update(updatedTransaction)
        }

        deleteBtn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Transaction")
                .setMessage("Are you sure you want to delete this?")
                .setPositiveButton("Delete") { _, _ ->
                    deleteTransactionWithUndo(rootView)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        closeBtn.setOnClickListener {
            finish()
        }
    }

    private fun deleteTransactionWithUndo(rootView: View) {
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "transactions"
        )
            .fallbackToDestructiveMigration()
            .build()

        val deletedItem = transaction

        GlobalScope.launch {
            db.transactionDao().delete(deletedItem)

            runOnUiThread {
                var undoClicked = false

                val snackbar = Snackbar.make(rootView, "Transaction deleted", Snackbar.LENGTH_LONG)

                snackbar.setAction("Undo") {
                    undoClicked = true

                    GlobalScope.launch {
                        db.transactionDao().insertAll(deletedItem)

                        runOnUiThread {
                            Toast.makeText(
                                this@DetailedActivity,
                                "Transaction restored",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }

                snackbar.addCallback(object : BaseTransientBottomBar.BaseCallback<Snackbar>() {
                    override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                        if (!undoClicked) {
                            finish()
                        }
                    }
                })

                snackbar.show()
            }
        }
    }

    private fun update(transaction: Transaction) {
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "transactions"
        )
            .fallbackToDestructiveMigration()
            .build()

        GlobalScope.launch {
            db.transactionDao().update(transaction)
            runOnUiThread {
                finish()
            }
        }
    }
}
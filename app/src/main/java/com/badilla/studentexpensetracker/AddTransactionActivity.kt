package com.badilla.studentexpensetracker

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.addTextChangedListener
import androidx.room.Room
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

class AddTransactionActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_transaction)

        val addTransactionBtn = findViewById<Button>(R.id.addTransactionBtn)
        val labelInput = findViewById<TextInputEditText>(R.id.labelInput)
        val amountInput = findViewById<TextInputEditText>(R.id.amountInput)
        val descriptionInput = findViewById<TextInputEditText>(R.id.descriptionInput)
        val labelLayout = findViewById<TextInputLayout>(R.id.labelLayout)
        val amountLayout = findViewById<TextInputLayout>(R.id.amountLayout)
        val closeBtn = findViewById<ImageButton>(R.id.closeBtn)

        val typeSpinner = findViewById<Spinner>(R.id.typeSpinner)
        val categorySpinner = findViewById<Spinner>(R.id.categorySpinner)
        val categoryContainer = findViewById<LinearLayout>(R.id.categoryContainer)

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
                if (position == 0) {
                    view.setTextColor(getColor(R.color.light_gray))
                } else {
                    view.setTextColor(getColor(R.color.black))
                }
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
                if (position == 0) {
                    view.setTextColor(getColor(R.color.light_gray))
                } else {
                    view.setTextColor(getColor(R.color.black))
                }
                return view
            }
        }
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        categorySpinner.adapter = categoryAdapter

        typeSpinner.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val selectedType = types[position]
                    categoryContainer.visibility =
                        if (selectedType == "Expense") View.VISIBLE else View.GONE
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            }

        labelInput.addTextChangedListener {
            if (!it.isNullOrEmpty()) {
                labelLayout.error = null
            }
        }

        amountInput.addTextChangedListener {
            if (!it.isNullOrEmpty()) {
                amountLayout.error = null
            }
        }

        addTransactionBtn.setOnClickListener {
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

            val finalAmount = if (selectedType == "Expense") {
                -kotlin.math.abs(rawAmount)
            } else {
                kotlin.math.abs(rawAmount)
            }

            val finalCategory = if (selectedType == "Expense") {
                selectedCategory
            } else {
                "Budget"
            }

            val transaction = Transaction(
                id = 0,
                label = label,
                amount = finalAmount,
                description = description,
                category = finalCategory,
                date = System.currentTimeMillis()
            )

            insert(transaction)
        }

        closeBtn.setOnClickListener {
            finish()
        }
    }

    private fun insert(transaction: Transaction) {
        val db = Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "transactions"
        )
            .fallbackToDestructiveMigration()
            .build()

        GlobalScope.launch {
            db.transactionDao().insertAll(transaction)
            runOnUiThread {
                finish()
            }
        }
    }


}
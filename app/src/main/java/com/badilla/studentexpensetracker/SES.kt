package com.badilla.studentexpensetracker

object SES {

    fun forecast(values: List<Double>, alpha: Double): Double {
        if (values.isEmpty()) return 0.0

        var forecast = values[0]
        for (i in 1 until values.size) {
            forecast = alpha * values[i - 1] + (1 - alpha) * forecast
        }
        return forecast
    }
}
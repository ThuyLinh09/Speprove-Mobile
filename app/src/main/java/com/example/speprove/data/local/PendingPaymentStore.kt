package com.example.speprove.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PendingPaymentStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("pending_payments", Context.MODE_PRIVATE)

    fun read(accountId: String): String? = preferences.getString(accountId, null)

    fun save(accountId: String, paymentId: String) {
        preferences.edit().putString(accountId, paymentId).apply()
    }

    fun clear(accountId: String, paymentId: String) {
        if (read(accountId) == paymentId) preferences.edit().remove(accountId).apply()
    }
}

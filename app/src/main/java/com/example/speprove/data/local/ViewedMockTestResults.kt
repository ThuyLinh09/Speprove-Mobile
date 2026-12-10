package com.example.speprove.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class ViewedMockTestResults @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = context.getSharedPreferences("viewed_mock_test_results", Context.MODE_PRIVATE)

    fun contains(sessionId: String) = preferences.getBoolean(sessionId, false)

    fun markViewed(sessionId: String) {
        preferences.edit().putBoolean(sessionId, true).apply()
    }
}

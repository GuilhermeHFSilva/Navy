package com.example.navy.data.local

import android.content.Context

/**
 * Persistência do endereço da API REST entre execuções do app (RF002).
 */
interface ServerSettingsStore {
    fun loadBaseUrl(): String?
    fun saveBaseUrl(url: String)
}

class SharedPreferencesServerSettingsStore(context: Context) : ServerSettingsStore {
    private val preferences = context.getSharedPreferences("navy_settings", Context.MODE_PRIVATE)

    override fun loadBaseUrl(): String? = preferences.getString(KEY_BASE_URL, null)

    override fun saveBaseUrl(url: String) {
        preferences.edit().putString(KEY_BASE_URL, url).apply()
    }

    private companion object {
        const val KEY_BASE_URL = "api_base_url"
    }
}

class InMemoryServerSettingsStore(private var baseUrl: String? = null) : ServerSettingsStore {
    override fun loadBaseUrl(): String? = baseUrl

    override fun saveBaseUrl(url: String) {
        baseUrl = url
    }
}

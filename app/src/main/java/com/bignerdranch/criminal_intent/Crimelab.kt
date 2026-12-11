package com.bignerdranch.criminal_intent

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

object CrimeLab {
    private const val PREFS_NAME = "crime_storage"
    private const val KEY_CRIMES = "saved_crimes_list"

    private lateinit var prefs: SharedPreferences
    private val gson = Gson()
    private var crimesList = mutableListOf<Crime>()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_CRIMES, null)
        if (json != null) {
            val type = object : TypeToken<List<Crime>>() {}.type
            crimesList = gson.fromJson(json, type)
        }
    }

    fun getAll(): List<Crime> = crimesList

    fun getById(id: UUID): Crime? = crimesList.find { it.id == id }

    fun save(crime: Crime) {
        val index = crimesList.indexOfFirst { it.id == crime.id }
        if (index != -1) {
            crimesList[index] = crime
        } else {
            crimesList.add(crime)
        }
        val json = gson.toJson(crimesList)
        prefs.edit().putString(KEY_CRIMES, json).apply()
    }
}
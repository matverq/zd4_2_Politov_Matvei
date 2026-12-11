package com.bignerdranch.criminal_intent

import java.util.Date
import java.util.UUID

data class Crime(
    val id: UUID = UUID.randomUUID(),
    var title: String = "",
    var date: Date = Date(),
    var isSolved: Boolean = false,
    var suspect: String = "",
    var suspectPhone: String = "",
    var category: String = "Административные (А-И / A-I)"
)
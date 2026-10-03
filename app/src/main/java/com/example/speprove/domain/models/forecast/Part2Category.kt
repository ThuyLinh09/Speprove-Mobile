package com.example.speprove.domain.models.forecast

enum class Part2Category(
    val value: String,
    val label: String
) {
    OBJECT("object", "Object"),
    PERSON("person", "Person"),
    EVENT("event", "Event"),
    ACTIVITY("activity", "Activity"),
    PLACE("place", "Place"),
    FAVOURITE("favourite", "Favourite")
}
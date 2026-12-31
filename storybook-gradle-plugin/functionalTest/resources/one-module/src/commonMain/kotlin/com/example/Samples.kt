package com.example

class Guests(val names: List<String>)

internal fun sampleGuests(): Guests = Guests(listOf("John Doe"))

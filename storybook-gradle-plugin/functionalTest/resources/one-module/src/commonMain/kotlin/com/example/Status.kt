package com.example

sealed interface Status {
    data object Pending : Status

    data class Paid(val amount: Int = 3, val note: String = "In cash\n\"Thanks\"") : Status

    sealed interface Late : Status {
        data class Days(val count: Int, val size: Size = Size.`Very big`) : Late
    }
}

internal data object Lost : Status

enum class Size {
    Small,
    `Very big`,
}

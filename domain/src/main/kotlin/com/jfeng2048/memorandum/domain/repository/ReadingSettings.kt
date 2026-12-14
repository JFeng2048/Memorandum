package com.jfeng2048.memorandum.domain.repository

import kotlinx.coroutines.flow.StateFlow

data class Atmosphere(
    val night: Boolean = true,
    val touchFeedback: Boolean = true,
)

interface ReadingSettings {
    val atmosphere: StateFlow<Atmosphere>
    fun setAtmosphere(value: Atmosphere)
    val accent: StateFlow<String>
    fun chooseAccent(key: String)
}

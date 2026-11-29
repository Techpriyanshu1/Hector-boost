package com.hector.devicemanager.models

enum class TerminalLevel(val tag: String) {
    INFO("INFO"),
    OK("OK"),
    WARN("WARN"),
    SEC("SEC"),
    ERROR("ERR")
}

data class TerminalLogEntry(
    val id: Long,
    val timestampMillis: Long,
    val source: String,
    val level: TerminalLevel,
    val message: String
)

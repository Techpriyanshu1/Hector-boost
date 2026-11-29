package com.hector.devicemanager.utilities

import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.models.TerminalLogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

object HectorEventBus {
    private const val MAX_ENTRIES = 250
    private val idCounter = AtomicLong(0L)
    private val _logs = MutableStateFlow<List<TerminalLogEntry>>(emptyList())
    val logs: StateFlow<List<TerminalLogEntry>> = _logs.asStateFlow()

    fun log(source: String, level: TerminalLevel, message: String) {
        val entry = TerminalLogEntry(
            id = idCounter.incrementAndGet(),
            timestampMillis = System.currentTimeMillis(),
            source = source,
            level = level,
            message = message
        )
        _logs.update { current ->
            val next = current + entry
            if (next.size > MAX_ENTRIES) next.takeLast(MAX_ENTRIES) else next
        }
    }

    fun clear() {
        _logs.value = emptyList()
        log("HECTOR", TerminalLevel.INFO, "Terminal event buffer cleared by user")
    }
}

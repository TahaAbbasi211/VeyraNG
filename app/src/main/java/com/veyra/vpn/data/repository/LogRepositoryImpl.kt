package com.veyra.vpn.data.repository

import com.veyra.vpn.domain.model.LogEntry
import com.veyra.vpn.domain.model.LogEvent
import com.veyra.vpn.domain.repository.LogRepository
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LogRepositoryImpl : LogRepository {
    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    override val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    override fun record(event: LogEvent, serverName: String?) {
        val entry = LogEntry(
            id = nextId.getAndIncrement(),
            timestampMillis = System.currentTimeMillis(),
            event = event,
            serverName = serverName,
        )
        _entries.update { current -> (listOf(entry) + current).take(MAX_ENTRIES) }
    }

    override fun clear() {
        _entries.value = emptyList()
    }

    private companion object {
        const val MAX_ENTRIES = 200
    }
}

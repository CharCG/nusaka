package com.nusaka.app.core.system

interface ReminderScheduler {
    fun enable(hour: Int, minute: Int)
    fun disable()
}

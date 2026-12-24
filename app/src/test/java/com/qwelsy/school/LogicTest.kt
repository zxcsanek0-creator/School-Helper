package com.qwelsy.school

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class LogicTest {
    private val day = listOf("Математика", "Історія", "", "", "", "", "")
    private val plan = Plan(List(5) { day }, List(7) { (510 + it * 55) to (555 + it * 55) })
    private fun at(d: Int, h: Int, m: Int) = info(plan, LocalDateTime.of(2026, 12, d, h, m)).state

    @Test fun states() {
        assertEquals(State.BEFORE_SCHOOL, at(21, 8, 0))
        assertEquals(State.LESSON, at(21, 8, 30))
        assertEquals(State.BREAK, at(21, 9, 15))
        assertEquals(State.LESSON, at(21, 9, 25))
        assertEquals(State.SCHOOL_FINISHED, at(21, 10, 10))
        assertEquals(State.WEEKEND, at(26, 10, 0))
    }
}

package com.dinohatchery.data.local.db

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun `문자열 목록을 저장했다가 그대로 되돌린다`() {
        val ids = listOf("velociraptor", "triceratops", "tyrannosaurus")
        assertEquals(ids, converters.toStringList(converters.fromStringList(ids)))
    }

    @Test
    fun `빈 목록과 쉼표가 들어간 값도 깨지지 않는다`() {
        assertEquals(emptyList<String>(), converters.toStringList(converters.fromStringList(emptyList())))
        val tricky = listOf("a,b", "c\"d", "")
        assertEquals(tricky, converters.toStringList(converters.fromStringList(tricky)))
    }
}

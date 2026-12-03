package com.lingslip.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BulkDeleteTest {
    @Test fun dedupes() = assertEquals(listOf(1L, 2L), BulkDelete.plan(listOf(1L, 2L, 1L)))
    @Test fun dropsNonPositive() = assertEquals(listOf(3L), BulkDelete.plan(listOf(0L, -1L, 3L)))
    @Test fun empty() = assertEquals(emptyList<Long>(), BulkDelete.plan(emptyList()))
}

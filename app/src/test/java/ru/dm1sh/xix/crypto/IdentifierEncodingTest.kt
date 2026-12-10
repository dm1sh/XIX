package ru.dm1sh.xix.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dm1sh.xix.core.utils.toByteArray
import ru.dm1sh.xix.core.utils.toLong

class IdentifierEncodingTest {
    @Test fun historicalIntEncodingIsUnchanged() {
        for (id in listOf(0, 42, -123, Int.MAX_VALUE, Int.MIN_VALUE)) {
            assertArrayEquals(id.toByteArray(), id.toLong().toByteArray())
            assertEquals(id.toLong(), id.toByteArray().toLong())
        }
    }

    @Test fun preservesLargeSignedIdentifiers() {
        for (id in listOf(200000550652L, -200000550652L, Long.MAX_VALUE, Long.MIN_VALUE)) {
            assertEquals(id, id.toByteArray().toLong())
        }
    }
}

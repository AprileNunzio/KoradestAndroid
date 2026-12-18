package com.nunziotech.koradest.core.database

import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LazyOpenHelperTest {

    @Test
    fun creationDoesNotResolveDelegate() {
        val calls = AtomicInteger()
        LazyOpenHelper("db") {
            calls.incrementAndGet()
            error("unreadable")
        }
        assertEquals(0, calls.get())
    }

    @Test
    fun accessSurfacesPassphraseFailure() {
        val helper = LazyOpenHelper("db") { error("unreadable") }
        assertThrows(IllegalStateException::class.java) { helper.writableDatabase }
    }

    @Test
    fun closeBeforeUseDoesNotResolveDelegate() {
        val calls = AtomicInteger()
        val helper = LazyOpenHelper("db") {
            calls.incrementAndGet()
            error("unreadable")
        }
        helper.close()
        assertEquals(0, calls.get())
    }

    @Test
    fun failedResolutionIsRetriedOnNextAccess() {
        val calls = AtomicInteger()
        val helper = LazyOpenHelper("db") {
            calls.incrementAndGet()
            error("unreadable")
        }
        repeat(2) { assertThrows(IllegalStateException::class.java) { helper.readableDatabase } }
        assertEquals(2, calls.get())
    }
}

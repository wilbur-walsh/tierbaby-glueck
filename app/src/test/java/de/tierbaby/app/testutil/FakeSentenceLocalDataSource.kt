package de.tierbaby.app.testutil

import de.tierbaby.app.data.local.SentenceLocalDataSource
import de.tierbaby.app.data.model.LineBook

class FakeSentenceLocalDataSource(
    private val book: LineBook = mapOf(null to listOf("Hallo du!")),
) : SentenceLocalDataSource {
    var readLinesCalls = 0
        private set
    var readSeenCalls = 0
        private set
    private var seen = 0L

    override fun readLines(): LineBook {
        readLinesCalls++
        return book
    }

    override fun readSeenCount(): Long {
        readSeenCalls++
        return seen
    }

    override fun incrementSeenCount(): Long = ++seen

    override fun resetSeenCount() {
        seen = 0
    }
}

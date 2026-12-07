package de.tierbaby.app.testutil

import de.tierbaby.app.data.model.Greeting
import de.tierbaby.app.notification.GreetingNotifier

class FakeGreetingNotifier(private val allowed: Boolean = true) : GreetingNotifier {
    val posted = mutableListOf<Greeting>()
    var cancelCalls = 0
        private set

    override fun canPost() = allowed

    override fun post(greeting: Greeting) {
        posted += greeting
    }

    override fun cancelShown() {
        cancelCalls++
    }
}

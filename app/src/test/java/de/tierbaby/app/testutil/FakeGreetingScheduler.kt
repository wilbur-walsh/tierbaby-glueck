package de.tierbaby.app.testutil

import de.tierbaby.app.notification.GreetingScheduler

class FakeGreetingScheduler : GreetingScheduler {
    var scheduleCalls = 0
        private set
    var cancelCalls = 0
        private set
    val nextCalls = mutableListOf<Boolean>()

    override fun scheduleDaily() {
        scheduleCalls++
    }

    override fun scheduleNext(greetedToday: Boolean) {
        nextCalls += greetedToday
    }

    override fun cancelDaily() {
        cancelCalls++
    }
}

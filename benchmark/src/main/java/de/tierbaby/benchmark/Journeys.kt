package de.tierbaby.benchmark

import androidx.benchmark.macro.MacrobenchmarkScope

const val PACKAGE_NAME = "de.lazyjoe.tierbaby"

/**
 * Wischt die oberste Karte nach links weg. Nicht nach rechts: das würde als „süß“
 * zählen und den Berechtigungsdialog öffnen, der die Messung blockiert.
 */
fun MacrobenchmarkScope.swipeCard() {
    val w = device.displayWidth
    val h = device.displayHeight
    device.swipe(w / 2, h / 2, 20, h / 2, 12)
    device.waitForIdle()
}

/** Tippt auf die Karte (Konfetti). */
fun MacrobenchmarkScope.tapCard() {
    device.click(device.displayWidth / 2, device.displayHeight / 2)
    Thread.sleep(800)
}

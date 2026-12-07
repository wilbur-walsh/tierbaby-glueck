package de.tierbaby.app

/** Was die App nach dem Tippen auf eine Push-Nachricht zeigen soll. */
sealed interface LaunchRequest {
    val animalId: String

    /** Den Namensdialog für dieses Tierbaby öffnen. */
    data class NamePrompt(override val animalId: String) : LaunchRequest

    /** Dieses Tierbaby oben auf den Stapel legen (es wünscht sich eine Geste). */
    data class ShowAnimal(override val animalId: String) : LaunchRequest
}

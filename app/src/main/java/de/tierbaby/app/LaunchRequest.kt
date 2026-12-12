package de.tierbaby.app

/** Was die App nach dem Tippen auf eine Push-Nachricht zeigen soll. */
sealed interface LaunchRequest {
    val animalId: String

    /** Der Text der Push-Nachricht; er wird auf der Karte des Tierbabys angezeigt. */
    val message: String?

    /** Das Tierbaby zeigen, seine Nachricht dazu und den Namensdialog öffnen. */
    data class NamePrompt(
        override val animalId: String,
        override val message: String? = null,
    ) : LaunchRequest

    /** Das Tierbaby oben auf den Stapel legen und seine Nachricht dazu zeigen. */
    data class ShowAnimal(
        override val animalId: String,
        override val message: String? = null,
    ) : LaunchRequest
}

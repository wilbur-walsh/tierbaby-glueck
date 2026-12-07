package de.tierbaby.app.data.model

import java.util.concurrent.TimeUnit

/**
 * Sehnsucht nach einer lieben Geste: Ein Tierbaby mit Namen, das so lange keine Geste
 * bekommen hat, bittet per Push-Nachricht darum. Danach fragt es frühestens nach
 * derselben Zeit erneut, damit es nie drängelt.
 */
object Longing {
    val AFTER_MILLIS: Long = TimeUnit.DAYS.toMillis(3)

    /** Bitten aus Sicht des Tierbabys; passen zu jedem Tier. */
    val MESSAGES: List<String> = listOf(
        "Ich hab dich sooo vermisst … Magst du mich mal wieder streicheln? " +
            "Ich würde mich riesig freuen! 🥺",
        "Psst … kraulst du mich mal wieder ein bisschen? " +
            "Ich wackel schon ganz aufgeregt hin und her! 💕",
        "Ich warte hier ganz geduldig … Hast du vielleicht ein kleines Leckerli für mich? 🍪",
        "Ein ganz kleines Kuscheln würde meinen ganzen Tag so schön machen. Bitte, bitte? 🤍",
        "Sagst du mir mal wieder etwas ganz Liebes? Dann hüpf ich vor Freude bis zum Mond! 🌙",
        "Ich hab mich extra hübsch gemacht. Magst du mich mal wieder knuddeln? 🥰",
    )
}

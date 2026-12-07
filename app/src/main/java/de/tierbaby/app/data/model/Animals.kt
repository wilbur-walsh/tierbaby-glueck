package de.tierbaby.app.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class Ear { Cat, Tuft, Bunny, Round, Mouse, Koala, Lamb, Flop, Deer }
enum class Nose { Dark, Pink, Koala, Beak, Bill, Snout, Smile, None }
enum class Part {
    Stripes, Spot, Teeth, Panda, Fox, Tuft, Wings, Fluff, Spikes, Whiskers, Flippers, Rings,
    Cheeks, Sloth, Face, Cow, Dots, ElephantEars, Trunk, Mane, Raccoon, Gills, RedPanda
}

/**
 * Bauplan eines Tierbabys.
 * Die Zeichnung entsteht daraus in [de.tierbaby.app.ui.components.drawAnimal].
 */
@Immutable
data class Animal(
    val id: String,
    val name: String,
    /** Eigene Sprüche: Startwerte für die Datenbank. */
    val lines: List<String>,
    val bg: Color,
    val fur: Color,
    val light: Color,
    val accent: Color = fur,
    val inner: Color = PINK,
    val earColor: Color? = null,
    val arm: Color? = null,
    val ear: Ear? = null,
    val nose: Nose = Nose.None,
    val muzzle: Boolean = false,
    val tall: Boolean = false,
    val small: Boolean = false,
    val parts: Set<Part> = emptySet(),
) {
    fun has(p: Part) = p in parts
}

val PINK = Color(0xFFFFB3C4)

/** Sprüche, gruppiert nach Tier-ID (null = passt zu allen). */
typealias LineBook = Map<String?, List<String>>

/** Sprüche, die zu jedem Tierchen passen. */
val GENERIC_LINES = listOf(
    "Hat dich heute schon ganz doll lieb.",
    "Schläft gleich ein. Pssst …",
    "Möchte mit dir unter eine Decke.",
    "Gibt dir einen kleinen Nasenstupser.",
    "Hat Schluckauf. Hicks!",
    "Gähnt gerade ganz riesig.",
    "Möchte dein Kuscheltier sein.",
    "Sagt: Du schaffst das heute!",
    "Ist heute schon dreimal umgekippt. Vor lauter Süßsein.",
    "Findet deine Socken sehr spannend.",
    "Würde dich jetzt so gern ganz fest drücken.",
    "Hat beschlossen, dass du sein Lieblingsmensch bist.",
    "Ist gerade sehr wichtig mit Nichtstun beschäftigt.",
    "Hat einen Mini-Mittagsschlaf hinter sich. Den fünften.",
    "Schickt dir ein kleines Küsschen.",
    "Möchte, dass du heute ganz lieb zu dir bist."
)

val ANIMALS: List<Animal> = listOf(
    Animal(
        id = "kaetzchen",
        name = "Kätzchen",
        lines = listOf(
            "Hat gerade sehr mutig „miau“ gesagt. Fast jedenfalls.",
            "Jagt seit zehn Minuten den eigenen Schwanz. Und gewinnt nicht.",
            "Schnurrt so laut, dass die Schnurrhaare zittern.",
            "Hat sich in einen Wollknäuel verliebt."
        ),
        bg = Color(0xFFFFE1EA),
        fur = Color(0xFFF6C48F),
        light = Color(0xFFFFF3E4),
        accent = Color(0xFFE9A25F),
        inner = Color(0xFFFFB3C4),
        ear = Ear.Cat,
        nose = Nose.Pink,
        muzzle = true,
        parts = setOf(Part.Stripes)
    ),
    Animal(
        id = "welpi",
        name = "Welpi",
        lines = listOf(
            "Wedelt so doll, dass der ganze Popo mitwackelt.",
            "Hat deinen Hausschuh adoptiert.",
            "Bringt dir stolz ein Stöckchen. Es ist ein Blatt.",
            "Bellt ganz leise „wuff“, damit keiner aufwacht."
        ),
        bg = Color(0xFFDFF1FF),
        fur = Color(0xFFEFD3AD),
        light = Color(0xFFFFF6EA),
        accent = Color(0xFFA9744F),
        ear = Ear.Flop,
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.Spot)
    ),
    Animal(
        id = "haeschen",
        name = "Häschen",
        lines = listOf(
            "Möchte bitte genau jetzt gestreichelt werden.",
            "Mümmelt seit dem Frühstück an einem einzigen Blatt.",
            "Hat einen Freudensprung gemacht und ist umgekippt.",
            "Wackelt mit dem Näschen, nur für dich."
        ),
        bg = Color(0xFFECE6FF),
        fur = Color(0xFFF7F0F3),
        light = Color(0xFFFFFFFF),
        inner = Color(0xFFFFB3C4),
        ear = Ear.Bunny,
        nose = Nose.Pink,
        muzzle = true,
        parts = setOf(Part.Teeth)
    ),
    Animal(
        id = "pandababy",
        name = "Pandababy",
        lines = listOf(
            "Ist schon wieder beim Bambus-Kauen eingeschlafen.",
            "Hat einen Purzelbaum versucht. Wurde ein Purzelplumps.",
            "Ist schwarz-weiß und ganz bunt vor Freude.",
            "Kuschelt sich in die nächste Astgabel."
        ),
        bg = Color(0xFFDCF5E3),
        fur = Color(0xFFFBFBF8),
        light = Color(0xFFFFFFFF),
        inner = Color(0xFF2D2630),
        earColor = Color(0xFF2D2630),
        arm = Color(0xFF2D2630),
        ear = Ear.Round,
        nose = Nose.Dark,
        parts = setOf(Part.Panda)
    ),
    Animal(
        id = "fuechschen",
        name = "Füchschen",
        lines = listOf(
            "Hat die buschigste Schwanzspitze der ganzen Lichtung.",
            "Springt kopfüber in den Schnee. Absichtlich.",
            "Ist ganz schlau und noch ein bisschen schläfrig.",
            "Hat für dich eine Beere aufgehoben."
        ),
        bg = Color(0xFFFFF1D6),
        fur = Color(0xFFF6965C),
        light = Color(0xFFFFF6EE),
        inner = Color(0xFFFFF6EE),
        ear = Ear.Cat,
        nose = Nose.Dark,
        tall = true,
        parts = setOf(Part.Fox)
    ),
    Animal(
        id = "kueken",
        name = "Küken",
        lines = listOf(
            "Piep. Piep piep. (Heißt: Du bist toll.)",
            "Ist erst seit gestern auf der Welt und findet alles super.",
            "Hat seinen ersten Wurm gesehen und sich erschrocken.",
            "Passt genau in eine Teetasse."
        ),
        bg = Color(0xFFE3F6FF),
        fur = Color(0xFFFFD84D),
        light = Color(0xFFFFEAA0),
        accent = Color(0xFFFFC933),
        nose = Nose.Beak,
        parts = setOf(Part.Tuft, Part.Wings)
    ),
    Animal(
        id = "ferkelchen",
        name = "Ferkelchen",
        lines = listOf(
            "Hat sich extra für dich im Matsch gewälzt.",
            "Quiekt vor Glück, wenn man es am Bauch krault.",
            "Hat ein Ringelschwänzchen. Mit Locke.",
            "Grunzt ganz leise im Schlaf."
        ),
        bg = Color(0xFFFFF3CF),
        fur = Color(0xFFFFC6D2),
        light = Color(0xFFFFDDE5),
        inner = Color(0xFFFF9FB5),
        ear = Ear.Cat,
        nose = Nose.Snout
    ),
    Animal(
        id = "baerchen",
        name = "Bärchen",
        lines = listOf(
            "Kuschelt am liebsten mit seinem eigenen Bauch.",
            "Hat Honig an der Nase und merkt es nicht.",
            "Übt schon mal Winterschlaf. Seit dem Mittag.",
            "Brummt ein Schlaflied."
        ),
        bg = Color(0xFFFFE6D9),
        fur = Color(0xFFC08D6A),
        light = Color(0xFFECD0B1),
        inner = Color(0xFFECD0B1),
        ear = Ear.Round,
        nose = Nose.Dark,
        muzzle = true
    ),
    Animal(
        id = "laemmchen",
        name = "Lämmchen",
        lines = listOf(
            "Ist zu 97 % Flausch und zu 3 % Hüpfen.",
            "Sagt „mäh“, meint aber „hab dich lieb“.",
            "Hüpft mit allen vier Beinen gleichzeitig.",
            "Ist eine kleine Wolke auf Beinen."
        ),
        bg = Color(0xFFE2F3E9),
        fur = Color(0xFFFFFAF2),
        light = Color(0xFFFFFFFF),
        accent = Color(0xFFF3D6C0),
        ear = Ear.Lamb,
        nose = Nose.Pink,
        parts = setOf(Part.Fluff)
    ),
    Animal(
        id = "igelchen",
        name = "Igelchen",
        lines = listOf(
            "Ganz piksig außen, ganz weich innen.",
            "Hat sich zu einer kleinen Kugel gerollt. Hallo, Kugel!",
            "Trägt ein Laubblatt auf den Stacheln. Wie ein Hut.",
            "Schnuffelt ganz neugierig an deinem Finger."
        ),
        bg = Color(0xFFF0E6FF),
        fur = Color(0xFFF6DCBD),
        light = Color(0xFFFFF0DD),
        accent = Color(0xFF8C6448),
        inner = Color(0xFFE7B98F),
        ear = Ear.Round,
        nose = Nose.Dark,
        parts = setOf(Part.Spikes)
    ),
    Animal(
        id = "robbenbaby",
        name = "Robbenbaby",
        lines = listOf(
            "Rollt sich lieber, als zu laufen. Verständlich.",
            "Hat die größten Kulleraugen am ganzen Strand.",
            "Klatscht mit den Flossen, wenn es dich sieht.",
            "Liegt am liebsten wie ein Würstchen in der Sonne."
        ),
        bg = Color(0xFFD9F0FF),
        fur = Color(0xFFF4F5FA),
        light = Color(0xFFFFFFFF),
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.Whiskers, Part.Flippers)
    ),
    Animal(
        id = "eulchen",
        name = "Eulchen",
        lines = listOf(
            "Will eigentlich wach bleiben. Klappt nicht so.",
            "Kann den Kopf fast ganz umdrehen. Übt noch.",
            "Schuhu! Das war ein Baby-Schuhu.",
            "Plustert sich auf und ist jetzt doppelt so rund."
        ),
        bg = Color(0xFFFFF0DC),
        fur = Color(0xFFBFA2DC),
        light = Color(0xFFF1E7FB),
        accent = Color(0xFFA98BC9),
        inner = Color(0xFFA98BC9),
        ear = Ear.Tuft,
        nose = Nose.Beak,
        parts = setOf(Part.Rings, Part.Wings)
    ),
    Animal(
        id = "maeuschen",
        name = "Mäuschen",
        lines = listOf(
            "Hat ein winziges Stück Käse versteckt. Nur für dich.",
            "Ist so klein, dass es in einen Fingerhut passt.",
            "Piepst ganz leise ein Liedchen.",
            "Putzt sich gerade sehr gründlich die Öhrchen."
        ),
        bg = Color(0xFFFFE9F2),
        fur = Color(0xFFD5CCD6),
        light = Color(0xFFF5F0F6),
        inner = Color(0xFFFFB3C4),
        ear = Ear.Mouse,
        nose = Nose.Pink,
        muzzle = true,
        parts = setOf(Part.Whiskers)
    ),
    Animal(
        id = "entchen",
        name = "Entchen",
        lines = listOf(
            "Watschelt schnurstracks in dein Herz.",
            "Quak! Das war das erste Quak überhaupt.",
            "Läuft allen hinterher. Gerade dir.",
            "Plantscht in einer Pfütze und ist sehr stolz."
        ),
        bg = Color(0xFFDFF4EC),
        fur = Color(0xFFFFE27A),
        light = Color(0xFFFFF2B8),
        accent = Color(0xFFFFD246),
        nose = Nose.Bill,
        parts = setOf(Part.Tuft, Part.Wings)
    ),
    Animal(
        id = "koalababy",
        name = "Koalababy",
        lines = listOf(
            "Hält sich gern fest. Am liebsten an dir.",
            "Schläft 20 Stunden am Tag. Die restlichen 4 auch fast.",
            "Hat ganz flauschige Puschelohren.",
            "Umarmt gerade sehr fest einen Ast."
        ),
        bg = Color(0xFFE7EFFF),
        fur = Color(0xFFC9CCD6),
        light = Color(0xFFF1F2F6),
        inner = Color(0xFFF4F5F8),
        ear = Ear.Koala,
        nose = Nose.Koala
    ),
    Animal(
        id = "otterchen",
        name = "Otterchen",
        lines = listOf(
            "Hält beim Schlafen Händchen, damit es nicht wegtreibt.",
            "Hat einen Lieblingsstein und zeigt ihn allen.",
            "Treibt auf dem Rücken und lässt sich schaukeln.",
            "Hat ganz nasse, ganz weiche Pfötchen."
        ),
        bg = Color(0xFFFDE4D6),
        fur = Color(0xFFA87C5F),
        light = Color(0xFFECD5C0),
        inner = Color(0xFF8D654B),
        ear = Ear.Round,
        nose = Nose.Dark,
        muzzle = true,
        small = true,
        parts = setOf(Part.Whiskers)
    ),
    Animal(
        id = "hamsterchen",
        name = "Hamsterchen",
        lines = listOf(
            "Hat beide Backen voll und ist sehr zufrieden.",
            "Rennt im Rad und kommt nirgends an. Egal!",
            "Hat ein Sonnenblumenkern-Versteck. Pssst.",
            "Ist gerade mitten im Putzen eingeschlafen."
        ),
        bg = Color(0xFFFFF4D1),
        fur = Color(0xFFF3C27E),
        light = Color(0xFFFFF3DF),
        inner = Color(0xFFFFC2B4),
        ear = Ear.Round,
        nose = Nose.Pink,
        muzzle = true,
        small = true,
        parts = setOf(Part.Cheeks)
    ),
    Animal(
        id = "faultierbaby",
        name = "Faultierbaby",
        lines = listOf(
            "Lächelt immer. Auch im Schlaf.",
            "Hat gerade ganz langsam „hallo“ gewunken.",
            "Braucht für eine Umarmung etwa zehn Minuten. Lohnt sich.",
            "Hängt einfach ein bisschen ab."
        ),
        bg = Color(0xFFE4F4DC),
        fur = Color(0xFFC7A98A),
        light = Color(0xFFF2E3CF),
        nose = Nose.Dark,
        parts = setOf(Part.Sloth)
    ),
    Animal(
        id = "pinguinkueken",
        name = "Pinguinküken",
        lines = listOf(
            "Trägt noch seinen grauen Flauschmantel.",
            "Rutscht auf dem Bauch und kichert dabei.",
            "Watschelt dir ganz wackelig entgegen.",
            "Wartet geduldig auf seinen Fisch."
        ),
        bg = Color(0xFFDCEEFF),
        fur = Color(0xFF9AA2B5),
        light = Color(0xFFFFFFFF),
        accent = Color(0xFF858DA1),
        nose = Nose.Beak,
        parts = setOf(Part.Face, Part.Wings)
    ),
    Animal(
        id = "kaelbchen",
        name = "Kälbchen",
        lines = listOf(
            "Muuuh! (Noch ein bisschen piepsig.)",
            "Hat lange Wimpern und weiß es ganz genau.",
            "Hüpft über die Wiese wie ein Gummiball.",
            "Leckt dir einmal quer über die Hand."
        ),
        bg = Color(0xFFE9F7DC),
        fur = Color(0xFFFFFFFF),
        light = Color(0xFFFFE4EA),
        accent = Color(0xFFF0F0F0),
        ear = Ear.Lamb,
        nose = Nose.Snout,
        parts = setOf(Part.Cow)
    ),
    Animal(
        id = "rehkitz",
        name = "Rehkitz",
        lines = listOf(
            "Steht zum ersten Mal auf allen vier Beinen. Wackel!",
            "Hat Pünktchen auf dem Rücken. Ganz viele.",
            "Versteckt sich im hohen Gras. Man sieht nur die Ohren.",
            "Guckt dich mit riesigen Augen an."
        ),
        bg = Color(0xFFFFF1E3),
        fur = Color(0xFFD99D66),
        light = Color(0xFFFFF1E0),
        inner = Color(0xFFFFC9B5),
        ear = Ear.Deer,
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.Dots)
    ),
    Animal(
        id = "elefantenbaby",
        name = "Elefantenbaby",
        lines = listOf(
            "Weiß noch nicht so richtig, was der Rüssel kann.",
            "Hat mit dem Rüssel aus Versehen sich selbst nassgespritzt.",
            "Läuft ganz dicht an Mamas Beinen.",
            "Hat die größten Kuschelohren der Savanne."
        ),
        bg = Color(0xFFE8E4FF),
        fur = Color(0xFFB9BFD6),
        light = Color(0xFFD5D9E8),
        nose = Nose.None,
        parts = setOf(Part.ElephantEars, Part.Trunk)
    ),
    Animal(
        id = "loewenbaby",
        name = "Löwenbaby",
        lines = listOf(
            "Übt sein erstes Brüllen. Es klingt wie ein Niesen.",
            "Ist der König im Kuscheln.",
            "Kaut auf Mamas Schwanzspitze herum.",
            "Purzelt durchs Gras und tut, als wäre das Absicht."
        ),
        bg = Color(0xFFFFF0C9),
        fur = Color(0xFFF2C372),
        light = Color(0xFFFFF1D6),
        accent = Color(0xFFF7D79A),
        inner = Color(0xFFE3A855),
        ear = Ear.Round,
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.Mane)
    ),
    Animal(
        id = "waschbaerchen",
        name = "Waschbärchen",
        lines = listOf(
            "Trägt eine Maske, ist aber ganz lieb.",
            "Wäscht gerade sehr gründlich eine Erdbeere.",
            "Hat kleine Händchen und benutzt sie für alles.",
            "Schaut nach, was in deiner Tasche ist."
        ),
        bg = Color(0xFFE6EAF2),
        fur = Color(0xFFC4BEC9),
        light = Color(0xFFFFFFFF),
        inner = Color(0xFFFFFFFF),
        ear = Ear.Cat,
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.Raccoon)
    ),
    Animal(
        id = "axolotl",
        name = "Axolotl",
        lines = listOf(
            "Lächelt einfach immer. Immer!",
            "Wedelt mit seinen flauschigen Kiemchen.",
            "Schwebt im Wasser und denkt an nichts.",
            "Ist pink, rund und zufrieden."
        ),
        bg = Color(0xFFE3F4FF),
        fur = Color(0xFFFFC1D6),
        light = Color(0xFFFFDBE7),
        nose = Nose.Smile,
        parts = setOf(Part.Gills)
    ),
    Animal(
        id = "alpakafohlen",
        name = "Alpakafohlen",
        lines = listOf(
            "Hat die flauschigste Frisur im ganzen Stall.",
            "Summt leise vor sich hin.",
            "Ist ganz weich und ein bisschen verwuschelt.",
            "Möchte dir sein Pony zeigen."
        ),
        bg = Color(0xFFFBEFE4),
        fur = Color(0xFFF3E2CC),
        light = Color(0xFFFFF8EE),
        inner = Color(0xFFE8C9A8),
        ear = Ear.Cat,
        nose = Nose.Dark,
        muzzle = true,
        tall = true,
        parts = setOf(Part.Fluff)
    ),
    Animal(
        id = "roter_panda",
        name = "Roter Panda",
        lines = listOf(
            "Hebt die Ärmchen, um groß auszusehen. Ist nicht groß.",
            "Hat einen gestreiften Puschelschwanz.",
            "Schläft eingerollt in einem Baum.",
            "Ist rot, rund und rundum knuffig."
        ),
        bg = Color(0xFFFFE3D6),
        fur = Color(0xFFD9693A),
        light = Color(0xFFFFFFFF),
        inner = Color(0xFFFFFFFF),
        arm = Color(0xFF5A2F24),
        ear = Ear.Cat,
        nose = Nose.Dark,
        muzzle = true,
        parts = setOf(Part.RedPanda)
    ),
    Animal(
        id = "haeschen_mocca",
        name = "Häschen Mocca",
        lines = listOf(
            "Ist schokobraun und zuckersüß.",
            "Hat sich ins Heu gekuschelt.",
            "Klopft mit dem Füßchen, wenn es sich freut.",
            "Macht Binkys. Das sind Freudensprünge!"
        ),
        bg = Color(0xFFFFE9DE),
        fur = Color(0xFFB98A6C),
        light = Color(0xFFF4E2D4),
        inner = Color(0xFFF2B3B8),
        ear = Ear.Bunny,
        nose = Nose.Pink,
        muzzle = true
    )
)

package de.tierbaby.app.data.model

/**
 * Tägliche Push-Nachrichten, geschrieben aus Sicht des Tierbabys.
 * Startwerte für die Tabelle `message`; Schlüssel = [Animal.id].
 */
val GREETINGS: Map<String, List<String>> = mapOf(
    "kaetzchen" to listOf(
        "Miau! Ich hab heute Nacht von dir geträumt. Du hast mich gekrault, " +
            "und ich hab ganz laut geschnurrt. 💕",
        "Ich hab dir mein Lieblingswollknäuel aufgehoben. Spielst du nachher mit mir?",
        "Ich sitze am Fenster und warte auf dich. Ganz geduldig. Fast.",
        "Schnurr, schnurr … das heißt in Katzensprache: Du bist mein Lieblingsmensch.",
    ),
    "welpi" to listOf(
        "Wuff! Ich freu mich so doll auf dich, dass mein ganzer Popo wackelt!",
        "Ich hab dir ein Stöckchen gebracht. Es ist zwar ein Blatt, aber es ist von Herzen. 🍃",
        "Guten Morgen! Heute wird ein toller Tag. Ich weiß das, ich hab's erschnüffelt.",
        "Ich hab auf deinen Hausschuh aufgepasst. Er ist nur ein kleines bisschen angeknabbert.",
    ),
    "haeschen" to listOf(
        "Hoppel, hoppel – ich bin extra zu dir gehoppelt, um Guten Morgen zu sagen! 🌸",
        "Ich wackel ganz doll mit dem Näschen. Das ist ein Kuss auf Häschenart.",
        "Ich hab dir das zarteste Kleeblatt der Wiese aufgehoben. Nur für dich.",
        "Heute bitte ganz viel kuscheln. Das ist ärztlich verordnet. Von mir.",
    ),
    "pandababy" to listOf(
        "Ich bin beim Bambus-Kauen eingeschlafen und hab von dir geträumt. 🐼",
        "Ich schick dir eine ganz weiche, ganz flauschige Panda-Umarmung!",
        "Ich hab versucht, einen Purzelbaum für dich zu machen. " +
            "Es wurde ein Plumps. Aber ein lieber!",
        "Schwarz-weiß bin ich, aber wenn ich an dich denk, werd ich ganz bunt.",
    ),
    "fuechschen" to listOf(
        "Ich hab dir die süßeste Beere vom ganzen Waldrand aufgehoben. 🍓",
        "Ich bin heute kopfüber in den Schnee gesprungen. Nur damit du lachst.",
        "Mein Schwänzchen ist heute extra buschig. Für dich gebürstet!",
        "Psst … ich hab ein Geheimnis: Du bist der liebste Mensch im ganzen Wald.",
    ),
    "kueken" to listOf(
        "Piep! Piep piep! (Das heißt: Ich hab dich lieb!) 🐣",
        "Ich bin heute schon dreimal umgekippt vor Freude, dass es dich gibt.",
        "Ich bin zwar noch ganz klein, aber mein Herz für dich ist riesengroß.",
        "Ich kuschel mich in eine Teetasse und denk an dich. Piep.",
    ),
    "ferkelchen" to listOf(
        "Oink! Ich hab mich extra für dich im schönsten Matsch gewälzt!",
        "Mein Ringelschwänzchen ringelt sich heute vor lauter Freude doppelt.",
        "Ich quiek ganz leise einen Guten-Morgen-Gruß in dein Ohr. 💗",
        "Wenn du mich am Bäuchlein kraulst, bin ich das glücklichste Ferkel der Welt.",
    ),
    "baerchen" to listOf(
        "Ich brumm dir ein kleines Morgenlied. Brumm, brumm, hab dich lieb!",
        "Ich hab Honig an der Nase und eine Bärenumarmung für dich. 🍯",
        "Heute ist ein guter Tag zum Kuscheln. Das sagt mein Bärchenbauch.",
        "Ich übe Winterschlaf. Aber für dich wach ich jederzeit auf.",
    ),
    "laemmchen" to listOf(
        "Mäh! Das heißt: Ich hüpf heute nur für dich über die Wiese! 🌼",
        "Ich bin ein kleines Wölkchen auf Beinen und schweb zu dir.",
        "Ich schick dir eine Portion Flausch. Bitte ganz fest drücken.",
        "Ich hab heute schon zehn Freudensprünge gemacht. Und die waren alle für dich.",
    ),
    "igelchen" to listOf(
        "Außen bin ich piksig, aber innen hab ich ganz viel Liebe für dich. 🦔",
        "Ich hab ein Laubblatt als Hut aufgesetzt. Sieht schick aus, oder?",
        "Ich roll mich zu einer kleinen Kugel und kuller zu dir.",
        "Schnuffel, schnuffel – ich hab dich schon von Weitem gerochen. Du riechst nach lieb.",
    ),
    "robbenbaby" to listOf(
        "Ich klatsch ganz doll mit den Flossen, weil ich an dich denke! 👏",
        "Ich lieg wie ein Würstchen in der Sonne und schick dir warme Grüße.",
        "Meine Kulleraugen sind heute extra groß. Damit ich dich besser lieb haben kann.",
        "Ich roll mich zu dir rüber. Laufen ist mir zu anstrengend.",
    ),
    "eulchen" to listOf(
        "Schuhu! Ich wollte die ganze Nacht wach bleiben, um an dich zu denken. 🌙",
        "Ich plustere mich auf, damit ich doppelt so viel Kuschelfläche für dich hab.",
        "Ich bin eine sehr weise Eule. Und ich weiß: Du schaffst heute alles.",
        "Ich dreh meinen Kopf ganz weit, nur um dich zu sehen.",
    ),
    "maeuschen" to listOf(
        "Ich hab ein winziges Stückchen Käse für dich versteckt. Such mal! 🧀",
        "Ich piepse dir ganz leise ein Liedchen ins Ohr.",
        "Ich bin so klein, ich pass in deine Hosentasche. Nimmst du mich mit?",
        "Ich hab mir die Öhrchen geputzt, damit ich dir heute gut zuhören kann.",
    ),
    "entchen" to listOf(
        "Quak! Ich watschel heute schnurstracks zu dir! 🐥",
        "Ich plantsch in einer Pfütze und denk dabei an dich.",
        "Ich lauf dir den ganzen Tag hinterher. Weil du so lieb bist.",
        "Mein erstes Quak war für dich. Mein zweites auch.",
    ),
    "koalababy" to listOf(
        "Ich halt mich ganz fest an dir. Heute lass ich dich nicht los. 🐨",
        "Ich hab 20 Stunden geschlafen und alle 20 von dir geträumt.",
        "Ich schick dir eine Puschelohren-Umarmung.",
        "Ganz langsam und ganz lieb: Guten Morgen, du!",
    ),
    "otterchen" to listOf(
        "Ich halt beim Schlafen Händchen. Willst du meine Hand sein? 🤍",
        "Ich hab dir meinen allerliebsten Lieblingsstein mitgebracht.",
        "Ich treib auf dem Rücken und schaukel dir einen lieben Gruß rüber.",
        "Mit nassen Pfötchen und trockenem Herzen: Ich hab dich lieb.",
    ),
    "hamsterchen" to listOf(
        "Ich hab beide Backen voll mit Liebe für dich. Pass auf, gleich platzen sie! 🐹",
        "Ich bin im Rad gerannt, aber nicht weggekommen. Ich bleib also einfach bei dir.",
        "Ich hab dir einen Sonnenblumenkern aufgehoben. Den besten!",
        "Ich bin beim Putzen eingeschlafen. Weck mich bitte mit einem Streichler.",
    ),
    "faultierbaby" to listOf(
        "Ich … hab … dich … lieb. (Hat ein bisschen gedauert, kommt aber von Herzen.) 💚",
        "Ich lächel immer. Aber wenn ich an dich denk, lächel ich noch mehr.",
        "Heute einfach mal ganz entspannt abhängen. Mit dir am liebsten.",
        "Ich hab dir ganz langsam gewunken. Hast du's gesehen?",
    ),
    "pinguinkueken" to listOf(
        "Ich watschel ganz wackelig zu dir und sag: Guten Morgen! 🐧",
        "Ich bin auf dem Bauch gerutscht und hab dabei an dich gedacht. Wiiie!",
        "Mein Flauschmantel ist warm genug für uns beide.",
        "Ich warte nicht nur auf meinen Fisch. Ich warte auch auf dich.",
    ),
    "kaelbchen" to listOf(
        "Muuuh! (Noch ganz piepsig, aber voller Liebe.) 🐮",
        "Ich hüpf heute wie ein Gummiball über die Wiese – nur für dich.",
        "Ich hab meine längsten Wimpern aufgesetzt. Für dich klimper ich.",
        "Ich schleck dir einmal quer über die Hand. Das ist ein Kälbchenkuss.",
    ),
    "rehkitz" to listOf(
        "Ich steh heute schon ganz sicher auf meinen vier Beinchen. Fast. 🦌",
        "Ich hab jeden einzelnen meiner Pünktchen für dich gezählt. Es sind ganz viele.",
        "Ich versteck mich im hohen Gras. Aber für dich guck ich raus.",
        "Mit meinen großen Augen seh ich nur eins: wie lieb du bist.",
    ),
    "elefantenbaby" to listOf(
        "Ich üb noch mit dem Rüssel. Aber eine Rüssel-Umarmung krieg ich schon hin! 🐘",
        "Ich hab mich aus Versehen nassgespritzt. Lachst du mit mir?",
        "Meine Ohren sind riesig. Damit ich alles höre, was du mir erzählst.",
        "Elefanten vergessen nie. Und ich vergess nie, wie lieb du bist.",
    ),
    "loewenbaby" to listOf(
        "Ich hab für dich gebrüllt! Es klang wie ein Niesen, aber es war ein Brüllen. 🦁",
        "Ich bin der König im Kuscheln. Und du bist mein Lieblingsmensch im ganzen Königreich!",
        "Ich purzel durchs Gras und tu so, als wär das Absicht. Nur für dich.",
        "Mutig wie ein Löwe und lieb wie ein Kätzchen: So bin ich. Und so bist du.",
    ),
    "waschbaerchen" to listOf(
        "Ich hab dir eine Erdbeere gewaschen. Ganz gründlich! 🍓",
        "Ich trag eine Maske, aber mein Herz siehst du trotzdem.",
        "Ich hab in deiner Tasche nachgeguckt. Da war leider kein Keks. " +
            "Aber Liebe ist ja auch gut.",
        "Mit meinen kleinen Händchen schick ich dir eine große Umarmung.",
    ),
    "axolotl" to listOf(
        "Ich lächel einfach immer. Heute lächel ich für dich! 💗",
        "Ich wedel mit meinen Kiemchen. Das heißt: Hallo, du Lieblingsmensch!",
        "Ich schweb im Wasser und denk an nichts. Außer an dich.",
        "Pink, rund und zufrieden – so fühl ich mich, wenn du an mich denkst.",
    ),
    "alpakafohlen" to listOf(
        "Ich hab meine flauschigste Frisur für dich aufgesetzt! ☁️",
        "Ich summ dir ein leises Alpaka-Lied. Hmmmm, hab dich lieb, hmmmm.",
        "Ich bin ganz weich und ein bisschen verwuschelt. Genau richtig zum Knuddeln.",
        "Ich zeig dir mein Pony. Toll, oder? Fast so toll wie du.",
    ),
    "roter_panda" to listOf(
        "Ich heb meine Ärmchen ganz hoch, damit du mich siehst. Hallo! 🧡",
        "Mein Puschelschwanz ist heute extra gestreift. Nur für dich.",
        "Ich hab mich im Baum eingerollt und an dich gedacht.",
        "Rot, rund und rundum verliebt in dich.",
    ),
    "haeschen_mocca" to listOf(
        "Ich mach Binkys! Das sind Freudensprünge, und sie sind alle für dich. 🤎",
        "Ich klopf mit dem Füßchen, weil ich mich so auf dich freu.",
        "Ich hab mich ins Heu gekuschelt und dir einen Platz frei gehalten.",
        "Schokobraun und zuckersüß schick ich dir einen Morgengruß.",
    ),
)

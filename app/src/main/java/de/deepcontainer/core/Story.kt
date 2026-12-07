package de.deepcontainer.core

import kotlinx.serialization.Serializable

/** Geschichte der Werkstatt: Hinweise (Notizbuch) und Fortschritt. Bleibt über Aufstiege erhalten. */
@Serializable
class StoryState(
    /** Gefundene Notizen: Id → Zeitpunkt. */
    var notes: MutableMap<String, Long> = mutableMapOf(),
    /** Im Notizbuch bereits angesehen. */
    var seen: MutableSet<String> = mutableSetOf(),
    /** Öffnungen der Lost Box seit Hinweis »Hinter der Wartungsklappe«. */
    var lostOpens: Int = 0,
    /** Antippen des Terminals seit dem dritten Zeichen. */
    var terminalTaps: Int = 0,
    var hatchTries: Int = 0,
)

/**
 * Ein Hinweis. Er erscheint als Zwischensequenz, die erst nach [minSeconds] geschlossen werden kann,
 * und wird danach im Notizbuch gespeichert.
 */
data class ClueDef(
    val id: String,
    val chapter: Int,
    val title: String,
    val icon: String,
    val lines: List<String>,
    /** Wohin die Spur als Nächstes führt (Notizbuch). */
    val next: String? = null,
    val sign: String? = null,
    val reward: String? = null,
    val minSeconds: Int = 7,
)

object Story {
    val chapters = listOf(
        0 to "Randnotizen",
        1 to "Kapitel 1 · Die Werkstatt",
        2 to "Kapitel 2 · Die Wartungsklappe",
        3 to "Kapitel 3 · Vier Zeichen",
        4 to "Kapitel 4 · Die zweite Klappe",
        5 to "Kapitel 5 · Der Grund",
    )

    /** Richtige Reihenfolge der zweiten Klappe. */
    val SIGNS = listOf("○", "△", "□", "✕")
    val ALL_SIGNS = listOf("○", "△", "□", "✕")

    val main: List<ClueDef> = listOf(
        ClueDef("c_welcome", 1, "Ein Zettel unter der Werkbank", "📜", listOf(
            "Wenn du das liest, gehört die Werkstatt jetzt dir.",
            "Ich habe hier jahrelang Container geöffnet. Alle. Immer wieder.",
            "Irgendwann habe ich gemerkt: Sie werden nicht leerer. Sie werden tiefer.",
            "Unter der Werkbank ist eine Wartungsklappe. Den Code habe ich nirgends aufgeschrieben.",
            "Nur… die Wanduhr bleibt manchmal stehen. Immer zur selben Zeit.",
            "– I.",
        ), next = "Achte auf die Wanduhr in der Werkstatt. Den Code gibst du in den Einstellungen unter »Wartungszugang« ein.", minSeconds = 8),
        ClueDef("c_hatch", 2, "Hinter der Wartungsklappe", "🔧", listOf(
            "Staub. Ein Schraubenschlüssel. Und noch ein Zettel.",
            "»Gut gemacht. Du bist weiter gekommen als die meisten.«",
            "»Hinter dieser Klappe ist eine zweite. Sie hat kein Zahlenschloss – sie will vier Zeichen.«",
            "»Ich habe die Zeichen in der Werkstatt verteilt. Wer sie alle findet, darf hinunter.«",
            "»Das erste liegt in einer Kiste, die niemandem gehörte.«",
            "– I.",
        ), next = "Eine Kiste, die niemandem gehörte… Öffne die Lost Box. Immer wieder.", minSeconds = 8),
        ClueDef("c_sign1", 3, "Ein Fetzen Papier in der Lost Box", "📦", listOf(
            "Zwischen Klebeband und Pappe: ein gefaltetes Stück Papier.",
            "Ein Kreis, mit Bleistift gezeichnet. Sehr sorgfältig.",
            "»Das zweite Zeichen kennt die Uhr. Sie bleibt nicht ohne Grund stehen.«",
        ), next = "Warte, bis die Wanduhr wieder 04:17 zeigt – und tippe sie an.", sign = "○", minSeconds = 7),
        ClueDef("c_sign2", 3, "Die stehengebliebene Uhr", "🕰️", listOf(
            "Du tippst auf die Uhr. Das Glas springt auf. Dahinter: ein winziges Fach.",
            "Ein Dreieck, eingeritzt ins Uhrwerk.",
            "»Um 04:17 bin ich zum ersten Mal hinuntergegangen. Das dritte Zeichen liegt tiefer. Grab.«",
        ), next = "Grab mit der Tiefenmine weiter nach unten (mindestens Schicht 4). Die Mine gibt es über die Forschung »Tiefenbohrung«.", sign = "△", minSeconds = 7),
        ClueDef("c_sign3", 3, "Etwas Hartes in der Mine", "⛏️", listOf(
            "Der Bohrer kreischt. Kein Gestein – eine kleine Metallkiste.",
            "Darin: ein Quadrat aus Draht.",
            "»Alles hier ist eine Kiste. Sogar die Werkstatt. Sogar du, wenn man genau hinsieht.«",
            "»Das letzte Zeichen bekommt nur, wer dem Terminal zuhört. Es zählt mit. Bis siebzehn.«",
        ), next = "Tippe im Maschinen-Tab auf das große Symbol des Research Terminals. Siebzehnmal.", sign = "□", minSeconds = 8),
        ClueDef("c_sign4", 3, "Das Terminal antwortet", "🖥️", listOf(
            "> ZÄHLER: 17",
            "> NACHRICHT GEFUNDEN · ABSENDER: I.",
            "> »Jetzt hast du alle vier. Die Reihenfolge ist die, in der du sie gefunden hast.«",
            "> »Die zweite Klappe ist dort, wo die erste war.«",
            "> VERBINDUNG GETRENNT",
        ), next = "Einstellungen → Wartungszugang: Gib die vier Zeichen in der Reihenfolge ein, in der du sie gefunden hast.", sign = "✕", minSeconds = 8),
        ClueDef("c_lantern", 4, "Die zweite Klappe", "🏮", listOf(
            "○ △ □ ✕ – es klickt. Viermal.",
            "Die Klappe gleitet zur Seite. Darunter: eine Leiter, die im Dunkeln verschwindet.",
            "Auf der obersten Sprosse steht eine Laterne. Sie brennt noch.",
            "»Ich bin nicht verschwunden. Ich bin nur tiefer. Nimm die Laterne – sie macht das Glück sichtbar.«",
            "»Wenn du alles gefunden hast, komm runter. Ich warte am Grund.«",
        ), next = "Vervollständige das Album (100 %). Dann führt die Leiter zum Grund.", reward = "Die Laterne: +10 % Glück – dauerhaft, auch nach jedem Aufstieg", minSeconds = 10),
        ClueDef("c_ground", 5, "Am Grund", "🕳️", listOf(
            "Du steigst die Leiter hinab. Sprosse um Sprosse. Die Laterne flackert.",
            "Unten: eine zweite Werkstatt. Genau wie deine. Nur älter.",
            "An der Werkbank sitzt niemand. Aber der Kaffee ist noch warm.",
            "Auf dem Tisch steht ein Container. Darauf: dein Name.",
            "Du öffnest ihn. Darin liegt ein Zettel – in deiner Handschrift.",
            "»Wenn du das liest, gehört die Werkstatt jetzt dir.«",
        ), reward = "Wahres Ende · +25 % Verkaufswert dauerhaft · Geheimer Gegenstand", minSeconds = 12),
    )

    val side: List<ClueDef> = listOf(
        ClueDef("s_opens", 0, "Strichliste an der Wand", "✏️", listOf("Tausend Container. Ich habe bei 999 aufgehört zu zählen, weil 1000 so endgültig klingt.", "– I."), minSeconds = 4),
        ClueDef("s_level", 0, "Klebezettel am Opener", "🗒️", listOf("Die Maschinen brummen nachts. Das ist normal.", "Wenn sie summen: auch normal.", "Wenn sie singen: Stecker ziehen."), minSeconds = 4),
        ClueDef("s_mine", 0, "Kreide an der Schachtwand", "🪨", listOf("Schicht 10. Hier unten ist es warm. Zu warm für Erde.", "Fast wie… eine Werkstatt."), minSeconds = 4),
        ClueDef("s_prestige", 0, "Eingeritzt in einen Kristall", "💎", listOf("Du hast alles zurückgesetzt und bist trotzdem noch hier.", "Die Kristalle erinnern sich. Ich auch."), minSeconds = 4),
        ClueDef("s_sock", 0, "Ein Etikett am Socken", "🧦", listOf("Ich hatte dir doch gesagt, du sollst den Socken nicht öffnen.", "(Hatte ich nicht? Dann jetzt.)"), minSeconds = 4),
        ClueDef("s_coffee", 0, "Ein Kaffeefleck mit Text", "☕", listOf("Das war MEIN Kaffee.", "Er war zwar kalt. Aber meiner."), minSeconds = 4),
        ClueDef("s_broke", 0, "Notiz im leeren Geldbeutel", "👛", listOf("Pleite? War ich auch mal.", "Tipp: Verkaufen hilft. Die Basic Can ist nie zu teuer."), minSeconds = 4),
    )

    val all = main + side
    val byId = all.associateBy { it.id }

    /** Laterne: dauerhaft mehr Glück. */
    const val LANTERN_LUCK = 0.10
    /** Wahres Ende: dauerhaft mehr Verkaufswert. */
    const val GROUND_SELL = 0.25

    val wrongReplies = listOf(
        "Die Klappe brummt abfällig. Falsche Reihenfolge.",
        "Klack. Nichts. Die Klappe hat Zeit – du auch?",
        "Eine Stimme von unten: »Nein.«",
        "Fast. Oder auch gar nicht. Die Klappe verrät es nicht.",
    )
}

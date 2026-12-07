package de.deepcontainer.core

/** Unerwartete Werkstatt-Vorfälle (nicht gespeichert, nur während das Spiel läuft). */
enum class IncidentKind(val title: String, val icon: String, val color: Long, val seconds: Double, val tap: Boolean) {
    DELIVERY("Lieferung!", "📦", 0xFF38BDF8, 25.0, true),
    GOLDEN("Ein goldener Container rollt herein!", "🌟", 0xFFFBBF24, 20.0, true),
    LUCKY("Glückssträhne", "🍀", 0xFF4ADE80, 60.0, false),
    MARKET("Marktfieber", "📈", 0xFFF472B6, 60.0, false),
    SIGNAL("Störsignal!", "📡", 0xFFF43F5E, 8.0, true),
    DEALER("Ein Händler klopft", "🧔", 0xFFC084FC, 30.0, true),
}

class Incident(val kind: IncidentKind, var left: Double, val text: String, val itemUid: Long = 0, val amount: Double = 0.0) {
    val total = kind.seconds
}

object Incidents {
    const val LUCK_BONUS = 0.5
    const val SELL_MULT = 1.5

    val radio = listOf(
        "Werkstatt-Funk: »Hat jemand meinen linken Socken gesehen? Der rechte ist untröstlich.«",
        "Werkstatt-Funk: »Achtung, die Basic Can ist heute im Angebot. Wie immer.«",
        "Werkstatt-Funk: »Bitte nicht auf die Maschinen klopfen. Sie klopfen zurück.«",
        "Werkstatt-Funk: »Der Duplicator sucht seinen Zwilling. Hinweise bitte an den Duplicator.«",
        "Werkstatt-Funk: »Wetter: bewölkt mit Aussicht auf Legendäres.«",
        "Werkstatt-Funk: »Kurze Durchsage: Unter der Werkbank ist nichts. Gar nichts. Weitergehen.«",
        "Werkstatt-Funk: »Die Mine meldet: Es ist dunkel. Wer hätte das gedacht.«",
        "Werkstatt-Funk: »Gefunden: ein Container in einem Container. Besitzer bitte melden.«",
        "Werkstatt-Funk: »Die Wanduhr bittet, nicht mehr angestarrt zu werden.«",
        "Werkstatt-Funk: »Heute im Angebot: Glück. Vorrat begrenzt. Eigentlich gar nicht vorrätig.«",
    )
}

package de.deepcontainer.core

/** Versteckte Easter-Egg-Gegenstände. Sie zählen nicht zum regulären 100-%-Abschluss, sondern zur Geheimsammlung. */
object Secrets {
    private fun s(id: String, name: String, emoji: String, desc: String, rarity: Rarity, cid: String, value: Double, cond: String) =
        ItemDef(id, name, emoji, desc, Category.SECRET, rarity, cid, 0, value, secret = true, condition = cond)

    val items: List<ItemDef> = listOf(
        s("secret_nothing", "THE NOTHING", "⬜", "Dieser Gegenstand existiert nicht. Bitte ignorieren Sie, dass Sie ihn halten. Gewicht: 0. Wert: trotzdem hoch. Beschreibung: […]", Rarity.TRANSCENDENT, "void", 5e10, "nothing"),
        s("secret_coffee", "THE DEVELOPER'S COFFEE", "☕", "Aufschrift: »Noch ein Feature, dann schlafe ich.« Der Kaffee ist kalt. Es ist 3 Uhr nachts.", Rarity.LEGENDARY, "basic", 25_000.0, "coffee"),
        s("secret_error", "ERROR 000", "⚠️", "Exception in thread \"container\": ItemNotFoundException: Gegenstand nicht gefunden. (Gefunden.)", Rarity.MYTHICAL, "tech", 4_000_000.0, "glitch"),
        s("secret_screw", "THE LAST SCREW", "🔩", "Die letzte Schraube. Wer sie entfernt, dem fällt die Werkstatt auseinander. Also bitte gut aufbewahren.", Rarity.MYTHICAL, "basic", 200_000.0, "screw"),
        s("secret_undefined", "UNDEFINED OBJECT", "�", "undefined", Rarity.ANCIENT, "quantum", 9e8, "undefined"),
        s("secret_label", "THE FORBIDDEN LABEL", "🏷️", "Kleingedruckt: »Achtung: Der einzelne Socken enthält mehr, als er sollte. Wartung: ..17«", Rarity.EPIC, "lost", 60_000.0, "label"),
        s("secret_sock", "THE INFINITE SOCK", "🧦", "Ein einzelner Socken, der angeblich unendlich viele Gegenstände enthält. Bisher gefunden: ein Fussel. Unendlich oft.", Rarity.TRANSCENDENT, "basic", 1e7, "sock"),
        s("secret_key", "Der Wartungsschlüssel", "🔧", "Für die Klappe unter der Werkbank. Dahinter: noch eine Klappe.", Rarity.LEGENDARY, "basic", 50_000.0, "code"),
        s("secret_copy", "Kopie von dir (unscharf)", "🫥", "Der Duplicator hat es zu gut gemeint. Sie winkt verlegen.", Rarity.EPIC, "basic", 8_000.0, "copy"),
        s("secret_wink", "Der zwinkernde Karton", "😉", "Hat dich schon länger beobachtet. Fand dich nett.", Rarity.RARE, "lost", 3_000.0, "wink"),
        s("secret_lantern", "Die Laterne", "🏮", "Brennt seit Jahren, ohne dass jemand nachfüllt. Macht das Glück sichtbar.", Rarity.TRANSCENDENT, "basic", 5e8, "story"),
        s("secret_note", "Ein Zettel in deiner Handschrift", "📝", "»Wenn du das liest, gehört die Werkstatt jetzt dir.« Du erinnerst dich nicht, das geschrieben zu haben.", Rarity.TRANSCENDENT, "archive", 2e12, "story"),
        s("secret_bottom", "Der Boden des Containers", "🕳️", "Du bist ganz unten angekommen. Darunter ist… noch etwas. Es gibt immer etwas Tieferes.", Rarity.TRANSCENDENT, "archive", 1e12, "complete"),
    )

    /** Dynamische Beschreibung für UNDEFINED OBJECT. */
    fun undefinedDescription(hour: Int, progress: Double): String = when {
        progress >= 0.99 -> "defined. Endlich. Du hast alles gefunden – außer einer Definition für mich."
        hour in 0..4 -> "null. Nachts ist es noch weniger definiert als sonst."
        hour in 5..11 -> "undefined (morgens). Kaffee würde helfen."
        hour in 12..17 -> "NaN. Bitte versuchen Sie es später erneut."
        else -> "[object Object]. Es weiß selbst nicht genau, was es ist."
    }

    const val MAINTENANCE_CODE = "0417"
}

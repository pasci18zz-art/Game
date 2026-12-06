package de.deepcontainer.core

/** Visuelle Effektart eines Modifikators – die UI zeichnet daraus Overlays auf das Gegenstandsbild. */
enum class ModFx { GOLD, STONE, GLOW, ANTIQUE, CRYSTAL, ELECTRIC, CURSE, HOLO, RUST, MOLTEN, COSMIC, UNSTABLE, DIAMOND, TIMEWARP, SHADOW, PERFECT, MINI, GIANT, RADIO, ETHER, INFINITE, GLITCH, LIQUID, FROZEN, PLATINUM, FADED, MYSTIC, OVERLOAD, DIVINE, ABSOLUTE, PRISM, ECHO }

/**
 * Modifikator-Definition.
 * @param weight relative Häufigkeit, sobald ein Modifikator gewürfelt wird.
 * @param unlock Freischalt-Flag (aus Forschung/Skills); null = von Anfang an möglich.
 */
data class ModifierDef(
    val id: String,
    val name: String,
    val adjective: String,
    val mult: Double,
    val weight: Double,
    val description: String,
    val fx: ModFx,
    val color: Long,
    val unlock: String? = null,
)

data class ComboDef(val id: String, val name: String, val mods: Set<String>, val bonus: Double, val description: String, val color: Long)

object Modifiers {
    val all: List<ModifierDef> = listOf(
        ModifierDef("rusty", "Verrostet", "Verrosteter", 1.5, 140.0, "Starke Rostspuren – Patina mit Charakter.", ModFx.RUST, 0xFFB45309),
        ModifierDef("gilded", "Vergoldet", "Vergoldeter", 2.0, 110.0, "Goldene Oberfläche. Sieht teurer aus, als es ist.", ModFx.GOLD, 0xFFFBBF24),
        ModifierDef("molten", "Geschmolzen", "Geschmolzener", 2.0, 90.0, "Verformte Oberfläche, leicht tropfend.", ModFx.MOLTEN, 0xFFF97316),
        ModifierDef("mini", "Miniaturisiert", "Miniaturisierter", 2.0, 90.0, "Extrem kleine Variante. Bitte nicht einatmen.", ModFx.MINI, 0xFF93C5FD),
        ModifierDef("frozen", "Gefroren", "Gefrorener", 2.0, 90.0, "Mit Eiskristallen überzogen.", ModFx.FROZEN, 0xFFA5F3FC),
        ModifierDef("petrified", "Versteinert", "Versteinerter", 2.5, 75.0, "Vollständig versteinert.", ModFx.STONE, 0xFFA8A29E),
        ModifierDef("electrified", "Elektrifiziert", "Elektrifizierter", 2.5, 70.0, "Knistert bei jeder Berührung.", ModFx.ELECTRIC, 0xFF67E8F9),
        ModifierDef("liquid", "Flüssig", "Flüssiger", 2.5, 60.0, "Wirkt flüssig, bleibt aber erstaunlich in Form.", ModFx.LIQUID, 0xFF38BDF8),
        ModifierDef("glowing", "Leuchtend", "Leuchtender", 3.0, 65.0, "Gibt eigenes Licht ab.", ModFx.GLOW, 0xFFFDE68A),
        ModifierDef("antique", "Antik", "Antiker", 3.0, 60.0, "Wirkt uralt, selbst wenn es das nicht ist.", ModFx.ANTIQUE, 0xFFD6B98C),
        ModifierDef("giant", "Gigantisch", "Gigantischer", 3.0, 55.0, "Überdimensionierte Variante.", ModFx.GIANT, 0xFF86EFAC),
        ModifierDef("holo", "Holografisch", "Holografischer", 3.5, 45.0, "Transparente Projektion mit Regenbogenkante.", ModFx.HOLO, 0xFF99F6E4),
        ModifierDef("crystal", "Kristallisiert", "Kristallisierter", 4.0, 38.0, "Besteht teilweise aus Kristall.", ModFx.CRYSTAL, 0xFF7DD3FC),
        ModifierDef("unstable", "Instabil", "Instabiler", 4.0, 35.0, "Unregelmäßige Energie. Nicht schütteln.", ModFx.UNSTABLE, 0xFFF0ABFC),
        ModifierDef("radioactive", "Radioaktiv", "Radioaktiver", 4.0, 32.0, "Leuchtende Warnsymbole. Rein dekorativ. Vermutlich.", ModFx.RADIO, 0xFFA3E635),
        ModifierDef("mysterious", "Geheimnisvoll", "Geheimnisvoller", 4.0, 30.0, "Ungewöhnliche Symbole, die niemand lesen kann.", ModFx.MYSTIC, 0xFFA78BFA, unlock = "mod_t2"),
        ModifierDef("cursed", "Verflucht", "Verfluchter", 5.0, 24.0, "Dunkle Aura. Der Vorbesitzer schweigt.", ModFx.CURSE, 0xFF7E22CE),
        ModifierDef("cosmic", "Kosmisch", "Kosmischer", 5.0, 22.0, "Sternenartige Effekte tanzen darüber.", ModFx.COSMIC, 0xFF818CF8),
        ModifierDef("perfect", "Perfekt", "Perfekter", 5.0, 22.0, "Makelloser Zustand. Kein einziger Kratzer.", ModFx.PERFECT, 0xFFF8FAFC),
        ModifierDef("platinum", "Platin", "Platin-", 5.0, 20.0, "Kühle metallische Oberfläche.", ModFx.PLATINUM, 0xFFE5E7EB, unlock = "mod_t2"),
        ModifierDef("shadow", "Schattenhaft", "Schattenhafter", 6.0, 16.0, "Dunkle, flackernde Erscheinung.", ModFx.SHADOW, 0xFF475569, unlock = "mod_t2"),
        ModifierDef("forgotten", "Vergessen", "Vergessener", 6.0, 15.0, "Verblasst. Niemand erinnert sich daran.", ModFx.FADED, 0xFFCBD5E1, unlock = "mod_t2"),
        ModifierDef("glitch", "Glitch", "Geglitchter", 7.0, 12.0, "Digitale Bildfehler in der Wirklichkeit.", ModFx.GLITCH, 0xFFF43F5E, unlock = "mod_t3"),
        ModifierDef("diamond", "Diamantbesetzt", "Diamantbesetzter", 8.0, 10.0, "Mit funkelnden Kristallen besetzt.", ModFx.DIAMOND, 0xFFE0F2FE, unlock = "mod_t3"),
        ModifierDef("ethereal", "Ätherisch", "Ätherischer", 8.0, 9.0, "Schwebt ganz leicht über dem Tisch.", ModFx.ETHER, 0xFFC7D2FE, unlock = "mod_t3"),
        ModifierDef("overcharged", "Überladen", "Überladener", 8.0, 9.0, "Viel zu viel Energie für ein Objekt.", ModFx.OVERLOAD, 0xFFFACC15, unlock = "mod_t3"),
        ModifierDef("prismatic", "Prismatisch", "Prismatischer", 9.0, 7.0, "Bricht Licht in alle Farben.", ModFx.PRISM, 0xFFF0ABFC, unlock = "mod_t3"),
        ModifierDef("timewarped", "Zeitverzerrt", "Zeitverzerrter", 10.0, 5.0, "Wirkt zeitlich verändert – manchmal gestern, manchmal morgen.", ModFx.TIMEWARP, 0xFF5EEAD4, unlock = "mod_t4"),
        ModifierDef("echo", "Echo", "Echoender", 12.0, 3.5, "Existiert gleichzeitig dreimal, leicht versetzt.", ModFx.ECHO, 0xFF93C5FD, unlock = "mod_t4"),
        ModifierDef("infinite", "Unendlich", "Unendlicher", 15.0, 2.0, "Ungewöhnliche, endlos verschachtelte Effekte.", ModFx.INFINITE, 0xFF22D3EE, unlock = "mod_t4"),
        ModifierDef("collector", "Sammlerstück", "Sammler-", 12.0, 3.0, "Exklusiv für Sammler mit 75 % Album. Mit Echtheitszertifikat.", ModFx.PERFECT, 0xFFFDE68A, unlock = "mod_collector"),
        ModifierDef("divine", "Göttlich", "Göttlicher", 20.0, 0.8, "Sehr seltene Variante mit sanftem Heiligenschein.", ModFx.DIVINE, 0xFFFEF3C7, unlock = "mod_t5"),
        ModifierDef("absolute", "Absolut", "Absoluter", 50.0, 0.15, "Extrem seltene Spezialvariante. Mehr geht nicht.", ModFx.ABSOLUTE, 0xFFFFFFFF, unlock = "mod_absolute"),
    )
    val byId: Map<String, ModifierDef> = all.associateBy { it.id }

    val combos: List<ComboDef> = listOf(
        ComboDef("stellar_gold", "Stellar Gold", setOf("gilded", "cosmic"), 1.5, "Gold, in dem Sterne schwimmen.", 0xFFFDE047),
        ComboDef("fossil_age", "Fossil Age", setOf("petrified", "antique"), 1.4, "So alt, dass selbst der Stein alt aussieht.", 0xFFD6D3D1),
        ComboDef("chrono_glitch", "Chrono Glitch", setOf("glitch", "timewarped"), 1.8, "Ein Fehler, der schon immer da war.", 0xFF2DD4BF),
        ComboDef("spirit_light", "Spirit Light", setOf("glowing", "ethereal"), 1.6, "Ein schwebendes, sanftes Leuchten.", 0xFFE0E7FF),
        ComboDef("deep_dark", "Deep Dark", setOf("cursed", "shadow"), 1.6, "Die Dunkelheit hat jetzt einen Besitzer.", 0xFF6D28D9),
        ComboDef("storm_core", "Storm Core", setOf("electrified", "overcharged"), 1.5, "Ein Gewitter in Taschengröße.", 0xFFFACC15),
        ComboDef("glacier_heart", "Glacier Heart", setOf("frozen", "crystal"), 1.4, "Kristall, der nie wieder auftaut.", 0xFFBAE6FD),
        ComboDef("lava_lamp", "Lava Lamp", setOf("molten", "glowing"), 1.3, "Gemütlich und leicht gefährlich.", 0xFFFB923C),
        ComboDef("phantom_holo", "Phantom Projection", setOf("holo", "forgotten"), 1.5, "Die Erinnerung an eine Projektion.", 0xFF99F6E4),
        ComboDef("royal_treasure", "Royal Treasure", setOf("platinum", "diamond"), 1.7, "Eines Königs würdig. Oder zweier.", 0xFFF1F5F9),
        ComboDef("nuclear_glow", "Nuclear Glow", setOf("radioactive", "glowing"), 1.3, "Leuchtet auch ohne Strom.", 0xFFA3E635),
        ComboDef("big_small", "Paradox Scale", setOf("giant", "mini"), 2.0, "Gleichzeitig riesig und winzig. Physik schmollt.", 0xFFF9A8D4),
        ComboDef("eternal_echo", "Eternal Echo", setOf("echo", "infinite"), 2.0, "Ein Echo ohne letzten Nachhall.", 0xFF67E8F9),
        ComboDef("heavenly_gold", "Heavenly Gold", setOf("divine", "gilded"), 1.8, "Goldener als Gold.", 0xFFFEF08A),
        ComboDef("rust_perfect", "Perfect Decay", setOf("rusty", "perfect"), 1.6, "Perfekt verrostet. Ein Widerspruch in Bestform.", 0xFFD97706),
    )

    /** Komb-Bonus = Produkt aller erfüllten Kombinationen. */
    fun combosFor(mods: List<String>): List<ComboDef> {
        val set = mods.toSet()
        return combos.filter { set.containsAll(it.mods) }
    }

    /** Begrenzung des Gesamtmultiplikators: oberhalb ×100 wächst er nur noch mit der Quadratwurzel. */
    const val SOFT_CAP = 100.0
    fun softCap(m: Double): Double = if (m <= SOFT_CAP) m else SOFT_CAP * Math.sqrt(m / SOFT_CAP)
}

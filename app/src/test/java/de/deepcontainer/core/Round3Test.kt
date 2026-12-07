package de.deepcontainer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class Round3Test {
    private fun engine(seed: Int = 1) = GameEngine(GameState(), Random(seed), { 1_000L }, { 12 })

    private fun clues(e: GameEngine): List<String> {
        val out = mutableListOf<String>()
        while (e.events.isNotEmpty()) { val ev = e.events.removeFirst(); if (ev is GameEvent.Clue) out += ev.clue.id }
        return out
    }

    @Test fun noFragmentsLeft() {
        assertNull(Machines.byId["extractor"])
        val e = engine()
        e.state.credits = 1e15
        e.state.researchDone += Research.all.map { it.id }; e.invalidate()
        for (m in Machines.all) for (u in m.upgrades) {
            val b = e.machineUpgradeBlocker(m.id, u.id)
            assertTrue("${m.id}/${u.id}: $b", b == null || b == "Maschine gesperrt")
        }
        val e2 = engine(); e2.state.credits = 1e15; e2.state.level = 99
        for (r in Research.all) { val b = e2.researchBlocker(r.id); assertTrue("${r.id}: $b", b == null || b.startsWith("Benötigt:") || b.startsWith("Benötigt Fähigkeit") || b == "Alle Forschungsplätze belegt") }
    }

    @Test fun lateLevelsAreSlower() {
        val e = engine()
        assertEquals(floor0(85.0 * Math.pow(5.0, 2.05) + 80.0), e.xpForLevel(5), 0.5)
        assertTrue(e.xpForLevel(20) > 1.8 * (85.0 * Math.pow(20.0, 2.05) + 80.0))
    }
    private fun floor0(d: Double) = kotlin.math.floor(d)

    @Test fun storyRunsThroughAllClues() {
        val e = engine(3)
        e.state.level = 3; e.afterAction()
        assertEquals(listOf("c_welcome"), clues(e))
        assertFalse(e.secondHatchOpen())
        assertTrue(e.enterCode("0417"))
        assertTrue("c_hatch" in clues(e))
        assertTrue(e.secondHatchOpen())
        // Zeichen 1: Lost Box
        e.state.c("lost").unlocked = true
        e.state.credits = 1e12
        var n = 0
        while (!e.hasNote("c_sign1") && n < 100) { e.open("lost"); n++ }
        assertTrue(e.hasNote("c_sign1"))
        assertTrue(e.clockMatters())
        // Zeichen 2: Uhr
        e.noteHint()
        assertTrue(e.hasNote("c_sign2"))
        // Zeichen 3: Mine
        e.state.researchDone += Research.all.first { "m_mine" in it.flags }.id; e.invalidate()
        while (!e.hasNote("c_sign3")) { assertTrue(e.startMine()); e.state.mine.remaining = 0.0; e.tick(0.1) }
        assertTrue(e.state.mine.depth >= 4)
        // Falsche Eingabe vor Zeichen 4
        assertFalse(e.enterSigns(Story.SIGNS).first)
        // Zeichen 4: Terminal 17×
        repeat(17) { e.tapMachine("terminal") }
        assertTrue(e.hasNote("c_sign4"))
        assertFalse(e.enterSigns(listOf("✕", "□", "△", "○")).first)
        val luckBefore = e.luck("basic")
        assertTrue(e.enterSigns(Story.SIGNS).first)
        assertTrue(e.hasNote("c_lantern"))
        assertTrue("secret_lantern" in e.state.discovered)
        assertEquals(luckBefore + Story.LANTERN_LUCK, e.luck("basic"), 1e-9)
        // Wahres Ende bei 100 %
        for (it in Items.regular) e.state.discovered.getOrPut(it.id) { Discovery(1) }
        e.events.clear()
        e.afterAction()
        assertTrue(e.hasNote("c_ground"))
        assertTrue("secret_note" in e.state.discovered)
        assertTrue(e.unreadNotes() > 0)
        e.markNotesSeen(); assertEquals(0, e.unreadNotes())
    }

    @Test fun storySurvivesPrestige() {
        val e = engine()
        e.state.level = 12; e.state.stats.creditsEarned = 1e9
        e.afterAction()
        assertTrue(e.hasNote("c_welcome"))
        e.state.story.notes["c_lantern"] = 1L; e.invalidate()
        assertTrue(e.doPrestige())
        assertTrue(e.hasNote("c_welcome"))
        assertTrue(e.effects()[Stat.LUCK] >= Story.LANTERN_LUCK)
    }

    @Test fun incidentsWork() {
        val e = engine(5)
        e.state.credits = 1e6
        assertNotNull(e.startIncident(IncidentKind.DELIVERY))
        val before = e.state.credits
        val (ok, out) = e.claimIncident()
        assertTrue(ok); assertNotNull(out); assertTrue(out!!.items.size >= 3)
        assertTrue("Lieferung ist gratis", e.state.credits >= before)
        assertNull(e.incident)
        e.startIncident(IncidentKind.LUCKY)
        val l = e.luck("basic")
        e.tick(61.0 / 13); repeat(13) { e.tick(5.0) }
        assertNull(e.incident)
        assertEquals(l - Incidents.LUCK_BONUS, e.luck("basic"), 1e-9)
        e.startIncident(IncidentKind.GOLDEN)
        val (ok2, out2) = e.claimIncident()
        assertTrue(ok2); assertTrue(out2!!.items.first().def.rarity >= Rarity.EPIC)
        // Händler: dreifacher Wert
        e.open("basic")
        if (e.state.tray.isNotEmpty()) {
            val inc = e.startIncident(IncidentKind.DEALER)!!
            val c0 = e.state.credits
            assertTrue(e.claimIncident().first)
            assertTrue(e.state.credits >= c0 + inc.amount - 1e-6)
        }
    }

    @Test fun incidentsComeByThemselves() {
        val e = engine(7)
        e.state.stats.totalOpens = 100
        var seen = 0
        repeat(20 * 60) { e.tick(1.0); if (e.incident != null) seen++ }
        assertTrue(e.events.any { it is GameEvent.IncidentStarted || (it is GameEvent.Toast && it.icon == "📻") })
    }
}

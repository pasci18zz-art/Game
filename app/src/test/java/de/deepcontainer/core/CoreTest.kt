package de.deepcontainer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CoreTest {
    private fun engine(seed: Int = 1) = GameEngine(GameState(), Random(seed), { 1_000L }, { 12 })

    @Test fun contentSize() {
        assertTrue("mind. 500 Gegenstände", Items.regular.size >= 500)
        assertTrue(Modifiers.all.size >= 30)
        assertTrue(Skills.all.size >= 50)
        assertTrue(Achievements.all.size >= 50)
        assertTrue(Research.all.size >= 30)
        assertEquals(7, Machines.all.size)
        assertEquals(Items.all.size, Items.all.map { it.id }.toSet().size)
    }

    @Test fun skillAndResearchReferencesExist() {
        for (s in Skills.all) for (r in s.requires) assertNotNull("Skill ${s.id} → $r", Skills.byId[r])
        for (r in Research.all) for (q in r.requires) assertNotNull("Forschung ${r.id} → $q", Research.byId[q])
    }

    @Test fun probabilitiesSumToOne() {
        val e = engine()
        for (c in Containers.all) {
            e.state.c(c.id).unlocked = true
            val o = e.odds(c.id)
            assertEquals(1.0, o.rarity.sumOf { it.second }, 1e-9)
            for ((_, list) in o.itemsByRarity) assertEquals(1.0, list.sumOf { it.second }, 1e-9)
            val total = e.availableItems(c.id).sumOf { o.itemChance(it.id) }
            assertEquals(1.0, total, 1e-9)
        }
    }

    @Test fun upgradesChangeOdds() {
        val e = engine()
        e.state.credits = 1e9
        val before = e.odds("basic").rarityChance(Rarity.LEGENDARY)
        assertTrue(e.buyUpgrade("basic", UpgradeType.LUCKY))
        val after = e.odds("basic").rarityChance(Rarity.LEGENDARY)
        assertTrue(after > before)
        assertEquals(1.0, e.odds("basic").rarity.sumOf { it.second }, 1e-9)
    }

    @Test fun valueUsesModifiersMultiplicatively() {
        val e = engine()
        val item = Items.byId.getValue("basic_rostiger_loeffel")
        val plain = e.valueOf(item, emptyList(), "basic", false).total
        val gl = e.valueOf(item, listOf("gilded", "glowing"), "basic", false).total
        assertEquals(plain * 6, gl, plain * 0.01 + 1)
        // Kombination Stellar Gold gibt Extrabonus
        val combo = e.valueOf(item, listOf("gilded", "cosmic"), "basic", false)
        assertTrue(combo.combos.any { it.id == "stellar_gold" })
        assertEquals(plain * 2 * 5 * 1.5, combo.total, plain * 0.01 + 1)
    }

    @Test fun softCapLimitsExplosion() {
        val e = engine()
        val item = Items.byId.getValue("basic_rostiger_loeffel")
        val v = e.valueOf(item, listOf("absolute", "divine", "infinite"), "basic", false)
        assertTrue(v.cappedMult < v.rawMult)
        assertTrue(v.cappedMult <= 100 * Math.sqrt(v.rawMult / 100) + 1e-6)
    }

    @Test fun openingDeductsCostAndRegistersOnce() {
        val e = engine()
        val cost = e.openCost("basic")
        val out = e.open("basic")!!
        assertEquals(cost, e.state.stats.creditsSpent, 1e-6)
        val inst = out.items.first()
        assertTrue(inst.itemId in e.state.discovered)
        assertEquals(1L, e.state.discovered.getValue(inst.itemId).count)
        // Verkauf hält Albumeintrag
        e.sellTray(inst.uid)
        assertTrue(inst.itemId in e.state.discovered)
        assertEquals(0.0, e.sellTray(inst.uid), 0.0) // kein doppelter Verkauf
    }

    @Test fun cannotOpenWithoutCredits() {
        val e = engine()
        e.state.credits = 0.0
        assertNull(e.open("basic"))
        assertNotNull(e.openBlocker("basic"))
        assertEquals(0.0, e.state.credits, 0.0)
    }

    @Test fun containerLevelTable() {
        assertEquals(1, Containers.levelFor(0))
        assertEquals(2, Containers.levelFor(10))
        assertEquals(3, Containers.levelFor(30))
        assertEquals(10, Containers.levelFor(1200))
    }

    @Test fun saveRoundtripAndCorruption() {
        val e = engine()
        repeat(30) { e.open("basic") }
        val text = SaveCodec.encode(e.state, 5)
        val back = SaveCodec.decode(text)!!
        assertEquals(e.state.credits, back.credits, 0.0)
        assertEquals(e.state.discovered.keys, back.discovered.keys)
        assertNull(SaveCodec.decode(text.replace("discovered", "discoverex")))
        assertNull(SaveCodec.decode("kaputt"))
    }

    @Test fun machinesPauseWithoutTicks() {
        val e = engine()
        e.state.researchDone += "mar_opener"; e.invalidate()
        e.state.credits = 1e6
        assertTrue(e.loadOpener("basic", 3))
        val opens = e.state.stats.totalOpens
        // Ohne tick passiert nichts (App geschlossen)
        assertEquals(opens, e.state.stats.totalOpens)
        repeat(40) { e.tick(0.5) }
        assertEquals(opens + 3, e.state.stats.totalOpens)
        assertEquals(0, e.state.opener.queued)
    }

    @Test fun researchNeedsClaim() {
        val e = engine()
        e.state.credits = 1e6
        assertTrue(e.startResearch("cr1"))
        repeat(200) { e.tick(1.0) }
        assertFalse("cr1" in e.state.researchDone)
        assertTrue(e.claimResearch("cr1"))
        assertTrue("cr1" in e.state.researchDone)
        assertFalse(e.claimResearch("cr1"))
    }

    @Test fun numberFormat() {
        Fmt.compact = true
        assertEquals("1.500", Fmt.num(1500.0))
        assertEquals("25,4K", Fmt.num(25_400.0))
        assertEquals("3,8M", Fmt.num(3_800_000.0))
        assertEquals("7,2B", Fmt.num(7_200_000_000.0))
        assertEquals("4,6T", Fmt.num(4.6e12))
        Fmt.compact = false
        assertEquals("25.400", Fmt.num(25_400.0))
        Fmt.compact = true
    }
}

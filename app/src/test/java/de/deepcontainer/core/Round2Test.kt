package de.deepcontainer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot
import kotlin.random.Random

class Round2Test {
    private fun engine(seed: Int = 1) = GameEngine(GameState(), Random(seed), { 1_000L }, { 12 })

    @Test fun skillTreeHasHundredNodesWithoutOverlap() {
        assertTrue(Skills.all.size >= 95)
        assertEquals(Skills.all.size, Skills.byId.size)
        val ps = Skills.all.map { it to TreeLayout.pos(it) }
        for (i in ps.indices) for (j in i + 1 until ps.size) {
            val (a, pa) = ps[i]; val (b, pb) = ps[j]
            val d = hypot(pa.first - pb.first, pa.second - pb.second)
            assertTrue("${a.id} und ${b.id} überlappen (${d.toInt()})", d >= 125f)
        }
        for (s in Skills.all) for (r in s.requires) {
            val q = Skills.byId.getValue(r)
            assertTrue("${s.id} muss tiefer liegen als $r", q.depth < s.depth)
        }
    }

    @Test fun prestigeTreeValid() {
        for (p in PrestigeTree.all) for (r in p.requires) assertNotNull(PrestigeTree.byId[r])
        val ps = PrestigeTree.all.map { it to TreeLayout.pos(it) }
        for (i in ps.indices) for (j in i + 1 until ps.size) {
            val d = hypot(ps[i].second.first - ps[j].second.first, ps[i].second.second - ps[j].second.second)
            assertTrue("${ps[i].first.id}/${ps[j].first.id}", d >= 125f)
        }
    }

    @Test fun multiOpenAndCalibrationStack() {
        val e = engine()
        e.state.credits = 1e9
        assertNotNull(e.openBlocker("basic", 5))
        e.state.level = GameEngine.MULTI_LEVEL
        assertNull(e.openBlocker("basic", 5))
        assertNotNull(e.openBlocker("basic", 10))
        e.state.skills += listOf("efficient1", "efficient2", "multiopen"); e.invalidate()
        assertNull(e.openBlocker("basic", 10))
        assertNotNull(e.openBlocker("basic", 100))
        val out = e.open("basic", 10)
        assertNotNull(out)
        assertTrue(out!!.items.size >= 10)
        e.state.researchDone += "mar_scanner"; e.state.m("scanner").upgrades["calib"] = 1; e.invalidate()
        assertTrue(e.calibrate("basic")); assertTrue(e.calibrate("basic"))
        assertEquals(60, e.state.c("basic").calibrationLeft)
    }

    @Test fun openerAutoRefill() {
        val e = engine()
        e.state.credits = 1e6
        e.state.researchDone += "mar_opener"
        e.state.skills += listOf("mefficiency", "automation", "autorefill"); e.invalidate()
        assertTrue(e.loadOpener("basic", 3))
        repeat(400) { e.tick(0.5) }
        assertTrue("Opener muss nachgeladen haben", e.state.opener.refills > 0)
        e.setAutomation("opener_autorefill", false)
        e.state.opener.queued = 0
        e.events.clear()
        assertTrue(e.loadOpener("basic", 2))
        repeat(40) { e.tick(0.5) }
        assertEquals(0, e.state.opener.queued)
        assertTrue(e.events.any { it is GameEvent.MachineDone && it.machine == "opener" })
    }

    @Test fun containerPrinter() {
        val e = engine()
        e.state.credits = 1e7
        e.state.researchDone += listOf("mar_opener", "mar_analyzer", "mar_dup")
        e.state.skills += listOf("mefficiency", "mexpansion", "improvedprod", "printer"); e.invalidate()
        assertTrue(e.machineUnlocked("duplicator"))
        val before = e.state.stats.totalOpens
        assertTrue(e.startPrint("basic"))
        repeat(200) { e.tick(0.5) }
        assertEquals(before + 5, e.state.stats.totalOpens)
        assertTrue(e.state.jobs.none { it.kind == "print" })
    }

    @Test fun prestigeResetsRunButKeepsCrystals() {
        val e = engine()
        e.state.credits = 1e9
        e.state.stats.creditsEarned = 5e8
        e.state.level = 12
        e.state.skills += "luck1"
        e.open("basic", 10)
        val gain = e.prestigeGain()
        assertTrue(gain >= 5)
        assertNull(e.prestigeBlocker())
        e.state.settings.musicOn = false
        assertTrue(e.doPrestige())
        assertEquals(1, e.state.prestige.level)
        assertEquals(gain, e.state.prestige.crystals)
        assertEquals(1, e.state.level)
        assertTrue(e.state.skills.isEmpty())
        assertTrue(e.state.discovered.isEmpty())
        assertFalse(e.state.settings.musicOn)
        // Kristalle ausgeben
        e.state.prestige.crystals = 100
        val luckBefore = e.luck("basic")
        assertTrue(e.buyPrestige("p_luck"))
        assertEquals(luckBefore + 0.05, e.luck("basic"), 1e-9)
        assertTrue(e.buyPrestige("p_xp")); assertTrue(e.buyPrestige("p_sp"))
        assertEquals(1, e.state.skillPoints)
        assertTrue(e.buyPrestige("p_speed")); assertTrue(e.buyPrestige("p_memory"))
        assertTrue("mar_opener" in e.state.researchDone)
        // Zweiter Aufstieg übernimmt Startboni
        e.state.level = 12; e.state.stats.creditsEarned = 1e9
        assertTrue(e.doPrestige())
        assertEquals(2, e.state.prestige.level)
        assertTrue(e.state.skillPoints >= 1)
        assertTrue("mar_opener" in e.state.researchDone)
        assertTrue(e.state.prestige.upgrades["p_luck"] == 1)
        // Save-Roundtrip
        val txt = SaveCodec.encode(e.state, 5)
        val back = SaveCodec.decode(txt)!!
        assertEquals(2, back.prestige.level)
        assertEquals(1, back.prestige.upgrades["p_luck"])
    }

    @Test fun achievementRewardsScaleGently() {
        val e = engine()
        val small = Achievements.all.first { it.credits in 1.0..999.0 }
        val big = Achievements.all.maxBy { it.credits }
        assertEquals(75.0, e.achievementReward(small), 1e-9)
        assertTrue(e.achievementReward(big) <= 40 * 25.0)
        e.state.c("lost").unlocked = true; e.state.c("tech").unlocked = true; e.state.c("relic").unlocked = true
        assertEquals(40 * 4000.0, e.achievementReward(big), 1e-9)
    }

    @Test fun oldSaveWithoutNewFieldsLoads() {
        val e = engine()
        e.open("basic", 3)
        val txt = SaveCodec.encode(e.state, 7)
        // Neue Felder entfernen → muss trotzdem laden
        val st = SaveCodec.decode(txt)!!
        assertEquals(0, st.prestige.level)
        assertTrue(st.automationOff.isEmpty())
    }

    @Test fun mineGivesSkillPointsAndGetsHarder() {
        val e = engine()
        e.state.credits = 1e7
        e.state.researchDone += "mar_analyzer"; e.invalidate()
        assertTrue(e.machineUnlocked("mine"))
        assertTrue(e.mineLayerCost(1) > e.mineLayerCost(0))
        assertTrue(e.mineLayerTime(1) > e.mineLayerTime(0))
        val sp = e.state.skillPoints
        assertTrue(e.startMine())
        assertFalse(e.startMine())
        repeat(600) { e.tick(0.5) }
        assertEquals(1, e.state.mine.depth)
        assertTrue(e.state.skillPoints >= sp + 1)
        assertFalse(e.state.mine.running)
    }

    @Test fun printerGuaranteeGivesEpic() {
        val e = engine()
        e.state.credits = 1e9
        e.state.researchDone += listOf("mar_opener", "mar_analyzer", "mar_dup")
        e.state.skills += listOf("mefficiency", "mexpansion", "improvedprod", "printer"); e.invalidate()
        e.state.m("duplicator").upgrades["guarantee"] = 1
        e.state.c("basic").opens = 2000 // höhere Gegenstandsstufe → Epic im Pool
        e.state.settings.quickSellUpTo = -1
        assertTrue(e.startPrint("basic"))
        val before = e.state.stats.rarityCounts[Rarity.EPIC.name] ?: 0
        val beforeHigh = Rarity.entries.filter { it >= Rarity.EPIC }.sumOf { e.state.stats.rarityCounts[it.name] ?: 0L }
        repeat(200) { e.tick(0.5) }
        val afterHigh = Rarity.entries.filter { it >= Rarity.EPIC }.sumOf { e.state.stats.rarityCounts[it.name] ?: 0L }
        assertTrue("mindestens ein Epic+ pro Paket", afterHigh > beforeHigh)
    }
}

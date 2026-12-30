package com.sabtain.neonshapemerge

import com.sabtain.neonshapemerge.engine.EngineCallbacks
import com.sabtain.neonshapemerge.engine.GameConstants
import com.sabtain.neonshapemerge.engine.Orb
import com.sabtain.neonshapemerge.engine.PhysicsEngine
import com.sabtain.neonshapemerge.engine.Xoshiro128
import com.sabtain.neonshapemerge.services.NetworkService
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeonShapeMergeTest {
    @Test
    fun xoshiro128IsDeterministic() {
        val a = Xoshiro128().apply { seed(20261230u xor 0x51A7F3C1u) }
        val b = Xoshiro128().apply { seed(20261230u xor 0x51A7F3C1u) }
        repeat(20) {
            assertEquals(a.nextInt(0, 4), b.nextInt(0, 4))
        }
    }

    @Test
    fun physicsEngineMergesIdenticalOrbs() {
        val engine = PhysicsEngine()
        engine.reset()
        val r = GameConstants.LevelRadii[0]
        engine.orbs.add(Orb(300f, 600f, level = 0, radius = r, mass = r * r, armed = true, scaleAnim = 1f))
        engine.orbs.add(Orb(310f, 600f, level = 0, radius = r, mass = r * r, armed = true, scaleAnim = 1f))
        engine.stepPhysics(GameConstants.FIXED_DT)
        assertEquals(1, engine.orbs.size)
        assertEquals(1, engine.orbs.first().level)
        assertEquals(10, engine.score)
        assertEquals(1, engine.combo)
    }

    @Test
    fun supernovaTriggersOnTier9Merge() {
        var hit = false
        val engine = PhysicsEngine(EngineCallbacks(onSupernova = { hit = true }))
        engine.reset()
        val r = GameConstants.LevelRadii[9]
        engine.orbs.add(Orb(280f, 500f, level = 9, radius = r, mass = r * r, armed = true))
        engine.orbs.add(Orb(320f, 500f, level = 9, radius = r, mass = r * r, armed = true))
        engine.stepPhysics(GameConstants.FIXED_DT)
        assertTrue(hit)
        assertTrue(engine.orbs.isEmpty())
        assertEquals(11000, engine.score)
    }

    @Test
    fun holdSwapPreservesQueue() {
        val engine = PhysicsEngine()
        engine.reset()
        engine.currentLevel = 2
        engine.nextLevel = 4
        engine.doHoldSwap()
        assertEquals(2, engine.holdLevel)
        assertEquals(4, engine.currentLevel)
        val third = engine.nextLevel
        engine.doHoldSwap()
        assertEquals(-1, engine.holdLevel)
        assertEquals(2, engine.currentLevel)
        assertEquals(4, engine.nextLevel)
        assertEquals(third, engine.queuedAfterNext)
    }

    @Test
    fun boardSerializationRoundTrips() {
        val engine = PhysicsEngine()
        engine.reset()
        engine.score = 1240
        engine.holdLevel = 3
        val r = GameConstants.LevelRadii[2]
        engine.orbs.add(Orb(220f, 540f, 12f, -40f, 2, r, r * r, armed = true, scaleAnim = 1f))
        val raw = engine.serializeBoard()
        val restored = PhysicsEngine()
        assertTrue(restored.deserializeBoard(raw))
        assertEquals(1240, restored.score)
        assertEquals(3, restored.holdLevel)
        assertEquals(1, restored.orbs.size)
        assertEquals(2, restored.orbs.first().level)
    }

    @Test
    fun leaderboardParsesAndSorts() {
        val json = JSONObject()
            .put("a", JSONObject().put("name", "PlayerA").put("score", 1200))
            .put("b", JSONObject().put("name", "Sabtain05").put("score", 18420))
            .put("c", JSONObject().put("name", "Invalid").put("score", 9999999))
        val entries = NetworkService.parseBoardJson(json)
        assertEquals(2, entries.size)
        assertEquals("Sabtain05", entries.first().name)
        assertEquals(18420, entries.first().score)
    }
}

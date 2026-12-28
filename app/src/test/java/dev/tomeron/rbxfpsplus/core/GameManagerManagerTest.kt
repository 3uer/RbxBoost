package dev.tomeron.rbxfpsplus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameManagerManagerTest {
    @Test fun parsesCurrentMode() {
        assertEquals("performance", GameManagerManager.parseCurrentMode(
            "com.roblox.client current mode: performance, available game modes: [standard,performance,custom]"
        ))
    }

    @Test fun parsesCustomFps() {
        val output = "Modes: {1=[Game Mode:1,Scaling:0.75,Fps:], 4=[Game Mode:4,Scaling:0.75,Use Angle:false,Fps:120,Loading Boost Duration:-1]}"
        assertEquals(120, GameManagerManager.parseCustomFps(output))
    }

    @Test fun emptyFpsIsNull() {
        assertEquals(null, GameManagerManager.parseCustomFps(
            "Modes: {4=[Game Mode:4,Scaling:0.75,Use Angle:false,Fps:,Loading Boost Duration:-1]}"
        ))
    }

    @Test fun detectsCustomSupport() {
        assertTrue(GameManagerManager.supportsCustomMode(
            "current mode: performance, available game modes: [standard,performance,custom]"
        ))
        assertFalse(GameManagerManager.supportsCustomMode(
            "current mode: performance, available game modes: [standard,performance]"
        ))
    }
}

package com.example

import com.example.data.KalamolaTunnelConfig
import org.amnezia.awg.config.Config
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedReader
import java.io.StringReader

class KalamolaConfigTest {

    @Test
    fun embeddedConfigParsesWithAmneziaWgObfuscation() {
        val configText = KalamolaTunnelConfig.buildConfigText()
        val config = Config.parse(BufferedReader(StringReader(configText)))

        val iface = config.`interface`
        assertEquals(KalamolaTunnelConfig.MTU, iface.mtu.orElse(-1))
        assertEquals(KalamolaTunnelConfig.AWG_JC, iface.junkPacketCount.orElse(-1))
        assertEquals(KalamolaTunnelConfig.AWG_JMIN, iface.junkPacketMinSize.orElse(-1))
        assertEquals(KalamolaTunnelConfig.AWG_JMAX, iface.junkPacketMaxSize.orElse(-1))
        assertEquals(KalamolaTunnelConfig.AWG_S1, iface.initPacketJunkSize.orElse(-1))
        assertEquals(KalamolaTunnelConfig.AWG_S2, iface.responsePacketJunkSize.orElse(-1))

        assertEquals(1, config.peers.size)
        val peer = config.peers[0]
        assertEquals(KalamolaTunnelConfig.ENDPOINT, peer.endpoint.get().toString())
        assertEquals(KalamolaTunnelConfig.PERSISTENT_KEEPALIVE, peer.persistentKeepalive.orElse(-1))
        assertTrue(peer.allowedIps.any { it.address is java.net.Inet4Address && it.mask == 0 })
        assertTrue(peer.allowedIps.any { it.address is java.net.Inet6Address && it.mask == 0 })

        val serialized = config.toAwgQuickString(true, false)
        assertTrue("Expected H1 in:\n$serialized", serialized.contains("${KalamolaTunnelConfig.AWG_H1}"))
        assertTrue("Expected H2 in:\n$serialized", serialized.contains("${KalamolaTunnelConfig.AWG_H2}"))
        assertTrue("Expected H3 in:\n$serialized", serialized.contains("${KalamolaTunnelConfig.AWG_H3}"))
        assertTrue("Expected H4 in:\n$serialized", serialized.contains("${KalamolaTunnelConfig.AWG_H4}"))
    }
}

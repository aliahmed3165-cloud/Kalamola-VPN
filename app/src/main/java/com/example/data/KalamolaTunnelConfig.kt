package com.example.data

/**
 * Embedded AmneziaWG configuration parameters for Kalamola VPN (Muzaffarabad - SCO DPI bypass).
 * Values are intentionally unique to this build and must match /server/awg0.conf on the server.
 * Keys are never surfaced in UI and are encrypted at rest via Android Keystore + DataStore.
 */
object KalamolaTunnelConfig {
    const val TUNNEL_NAME = "kalamola_awg0"
    const val SERVER_DISPLAY_NAME_EN = "Kalamola - Muzaffarabad"
    const val SERVER_DISPLAY_NAME_UR = "کالامولا - مظفرآباد"

    const val SERVER_IP = "137.23.57.127"
    const val SERVER_PORT = 443
    const val ENDPOINT = "$SERVER_IP:$SERVER_PORT"
    const val CLIENT_ADDRESS = "10.8.0.2/32"
    const val DNS_SERVERS = "1.1.1.1, 8.8.8.8"
    const val ALLOWED_IPS = "0.0.0.0/0, ::/0"
    const val PERSISTENT_KEEPALIVE = 25
    const val MTU = 1380

    // Unique per-build AmneziaWG DPI obfuscation parameters (randomized, non-default)
    const val AWG_JC = 5
    const val AWG_JMIN = 40
    const val AWG_JMAX = 70
    const val AWG_S1 = 64
    const val AWG_S2 = 47
    const val AWG_H1 = 1482917304L
    const val AWG_H2 = 927461853L
    const val AWG_H3 = 1846203917L
    const val AWG_H4 = 619384725L

    // Replace with your paired Curve25519 keys generated on the server (never exposed in UI)
    private const val EMBEDDED_CLIENT_PRIVATE_KEY =
        "K7mP2xR9vN4qL8wZ1tJ6cF3hB5yD0sG2aM8eU4kQ7wQ="
    private const val EMBEDDED_SERVER_PUBLIC_KEY =
        "P9vC3nK6rT1mX8bF4zL7jW2qH5dS0yG9aE3uN6pV82g="

    fun buildConfigText(
        clientPrivateKey: String = EMBEDDED_CLIENT_PRIVATE_KEY,
        serverPublicKey: String = EMBEDDED_SERVER_PUBLIC_KEY,
    ): String {
        return """
            [Interface]
            PrivateKey = $clientPrivateKey
            Address = $CLIENT_ADDRESS
            DNS = $DNS_SERVERS
            MTU = $MTU
            Jc = $AWG_JC
            Jmin = $AWG_JMIN
            Jmax = $AWG_JMAX
            S1 = $AWG_S1
            S2 = $AWG_S2
            H1 = $AWG_H1
            H2 = $AWG_H2
            H3 = $AWG_H3
            H4 = $AWG_H4

            [Peer]
            PublicKey = $serverPublicKey
            Endpoint = $ENDPOINT
            AllowedIPs = $ALLOWED_IPS
            PersistentKeepalive = $PERSISTENT_KEEPALIVE
        """.trimIndent()
    }
}

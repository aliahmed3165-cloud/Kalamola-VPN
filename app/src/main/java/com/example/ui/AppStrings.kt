package com.example.ui

enum class AppLanguage(val code: String) {
    URDU("ur"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            if (code == "en") ENGLISH else URDU
    }
}

data class LocalizedStrings(
    val appTitle: String,
    val appSubtitle: String,
    val connectLabel: String,
    val disconnectLabel: String,
    val connectingLabel: String,
    val statusDisconnected: String,
    val statusConnecting: String,
    val statusConnected: String,
    val statusReconnecting: String,
    val statusKillSwitch: String,
    val dpiProtectionBadge: String,
    val serverLabel: String,
    val serverValue: String,
    val connectedTimeLabel: String,
    val downloadLabel: String,
    val uploadLabel: String,
    val protectionSummary: String,
    val noLogsNote: String,
    val permissionHint: String,
    val switchLangLabel: String,
)

object AppStrings {
    val Urdu = LocalizedStrings(
        appTitle = "کالامولا وی پی این",
        appSubtitle = "تیز اور محفوظ انٹرنیٹ",
        connectLabel = "کنیکٹ کریں",
        disconnectLabel = "منقطع کریں",
        connectingLabel = "انتظار کریں...",
        statusDisconnected = "وی پی این منقطع ہے",
        statusConnecting = "محفوظ رابطہ جوڑا جا رہا ہے...",
        statusConnected = "محفوظ طریقے سے جڑا ہوا ہے",
        statusReconnecting = "دوبارہ جڑ رہا ہے (3 سیکنڈ)...",
        statusKillSwitch = "کل سوئچ فعال — انٹرنیٹ محفوظ ہے",
        dpiProtectionBadge = "SCO DPI تحفظ: آن",
        serverLabel = "سرور",
        serverValue = "کالامولا - مظفرآباد",
        connectedTimeLabel = "جڑنے کا وقت",
        downloadLabel = "ڈاؤن لوڈ",
        uploadLabel = "اپ لوڈ",
        protectionSummary = "آٹو ری کنیکٹ، کل سوئچ اور رات کی اسپیڈ کی حفاظت فعال ہے",
        noLogsNote = "کوئی لاگ محفوظ نہیں ہوتا • مکمل ٹنل",
        permissionHint = "کنیکٹ کرنے کے لیے اینڈرائیڈ وی پی این کی اجازت دیں",
        switchLangLabel = "EN",
    )

    val English = LocalizedStrings(
        appTitle = "Kalamola VPN",
        appSubtitle = "Fast & Private Internet",
        connectLabel = "CONNECT",
        disconnectLabel = "DISCONNECT",
        connectingLabel = "PLEASE WAIT...",
        statusDisconnected = "Disconnected",
        statusConnecting = "Establishing secure tunnel...",
        statusConnected = "Connected & Protected",
        statusReconnecting = "Reconnecting in 3s...",
        statusKillSwitch = "Kill Switch Active — Leak Blocked",
        dpiProtectionBadge = "SCO DPI Protection: ON",
        serverLabel = "Server",
        serverValue = "Kalamola - Muzaffarabad",
        connectedTimeLabel = "Connected Time",
        downloadLabel = "Download",
        uploadLabel = "Upload",
        protectionSummary = "Auto-Reconnect, Kill Switch & Night Throttle Shield active",
        noLogsNote = "Strict No-Logs • Full Tunnel",
        permissionHint = "Grant Android VPN permission to connect",
        switchLangLabel = "اردو",
    )

    fun forLanguage(language: AppLanguage): LocalizedStrings =
        if (language == AppLanguage.URDU) Urdu else English
}

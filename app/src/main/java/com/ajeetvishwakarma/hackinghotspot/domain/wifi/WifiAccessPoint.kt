package com.ajeetvishwakarma.hackinghotspot.domain.wifi

data class WifiAccessPoint(
    val ssid: String,
    val bssid: String?,
    val rssi: Int,
    val signalPercent: Int,
    val frequencyMhz: Int,
    val security: String,
) {
    val signalQuality: SignalQuality
        get() = when {
            rssi >= -50 -> SignalQuality.EXCELLENT
            rssi >= -60 -> SignalQuality.GOOD
            rssi >= -70 -> SignalQuality.FAIR
            else -> SignalQuality.WEAK
        }

    val band: String
        get() = when (frequencyMhz) {
            in 2400..2499 -> "2.4 GHz"
            in 4900..5899 -> "5 GHz"
            in 5925..7125 -> "6 GHz"
            in 57000..71000 -> "60 GHz"
            else -> "Unknown band"
        }

    val channel: Int?
        get() = when (frequencyMhz) {
            2484 -> 14
            in 2412..2472 -> (frequencyMhz - 2407) / 5
            in 4900..4999 -> (frequencyMhz - 4000) / 5
            in 5000..5895 -> (frequencyMhz - 5000) / 5
            5935 -> 2
            in 5955..7115 -> (frequencyMhz - 5950) / 5
            else -> null
        }

    val signalQualityLabel: String
        get() = when (signalQuality) {
            SignalQuality.EXCELLENT -> "Excellent"
            SignalQuality.GOOD -> "Good"
            SignalQuality.FAIR -> "Fair"
            SignalQuality.WEAK -> "Weak"
        }
}

enum class SignalQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    WEAK,
}

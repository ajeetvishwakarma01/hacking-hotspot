package com.ajeetvishwakarma.hackinghotspot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.SignalQuality
import com.ajeetvishwakarma.hackinghotspot.domain.wifi.WifiAccessPoint

@Composable
fun SignalStrengthIndicator(
    accessPoint: WifiAccessPoint,
    showLabel: Boolean = true,
) {
    val activeColor = when (accessPoint.signalQuality) {
        SignalQuality.EXCELLENT, SignalQuality.GOOD -> MaterialTheme.colorScheme.primary
        SignalQuality.FAIR -> MaterialTheme.colorScheme.secondary
        SignalQuality.WEAK -> MaterialTheme.colorScheme.error
    }
    val activeBars = when (accessPoint.signalQuality) {
        SignalQuality.EXCELLENT -> 4
        SignalQuality.GOOD -> 3
        SignalQuality.FAIR -> 2
        SignalQuality.WEAK -> 1
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        (1..4).forEach { bar ->
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((5 + bar * 3).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (bar <= activeBars) {
                            activeColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                        },
                    ),
            )
        }
        if (showLabel) {
            Text(
                text = "${accessPoint.signalQualityLabel} · ${accessPoint.signalPercent}%",
                style = MaterialTheme.typography.labelMedium,
                color = activeColor,
            )
        }
    }
}

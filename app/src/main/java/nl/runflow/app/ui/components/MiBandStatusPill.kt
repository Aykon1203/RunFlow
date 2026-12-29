package nl.runflow.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import nl.runflow.app.model.BandConnectionState
import nl.runflow.app.model.BandConnectionStatus
import nl.runflow.app.ui.theme.RunFlowColors

@Composable
fun MiBandStatusPill(
    bandState: BandConnectionState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnected = bandState.status == BandConnectionStatus.CONNECTED
    val isBusy = bandState.status == BandConnectionStatus.CONNECTING ||
        bandState.status == BandConnectionStatus.RECONNECTING ||
        bandState.status == BandConnectionStatus.SCANNING

    val dotColor = when {
        isConnected -> RunFlowColors.SuccessGreen
        isBusy -> RunFlowColors.SportOrange
        else -> RunFlowColors.TextMuted
    }

    val label = when {
        isConnected && bandState.heartRateBpm != null -> "${bandState.heartRateBpm} bpm"
        isConnected -> bandState.deviceName ?: "Mi Band verbonden"
        bandState.status == BandConnectionStatus.RECONNECTING -> "Herverbinden..."
        bandState.status == BandConnectionStatus.CONNECTING -> "Verbinden..."
        else -> "Koppel Mi Band"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(RunFlowColors.SurfaceElevated)
            .border(
                width = 1.dp,
                color = if (isConnected) RunFlowColors.SuccessGreen.copy(alpha = 0.5f) else RunFlowColors.Border,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(Modifier.width(7.dp))
        Icon(
            imageVector = when {
                isConnected && bandState.heartRateBpm != null -> Icons.Rounded.Favorite
                isConnected -> Icons.Rounded.BluetoothConnected
                else -> Icons.Rounded.Bluetooth
            },
            contentDescription = "Mi Smart Band status",
            tint = if (isConnected && bandState.heartRateBpm != null) RunFlowColors.HeartCoral else Color.White,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = RunFlowColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

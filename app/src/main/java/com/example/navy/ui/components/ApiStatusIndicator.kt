package com.example.navy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.ui.theme.MockBadgeAmber
import com.example.navy.ui.theme.ShipStatusConfirmedColor
import com.example.navy.ui.theme.TideLowColor

/**
 * Pílula com o estado atual da conexão REST (RF001).
 */
@Composable
fun ApiStatusIndicator(
    state: ApiConnectionState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val color = when (state) {
        ApiConnectionState.NotTested -> MockBadgeAmber
        ApiConnectionState.Testing -> MaterialTheme.colorScheme.primary
        is ApiConnectionState.Online -> ShipStatusConfirmedColor
        is ApiConnectionState.Offline -> TideLowColor
    }
    val label = when (state) {
        ApiConnectionState.NotTested -> "API não testada"
        ApiConnectionState.Testing -> "Testando…"
        is ApiConnectionState.Online -> "API online • ${state.latencyMs} ms"
        is ApiConnectionState.Offline -> "API offline"
    }
    val shape = RoundedCornerShape(50)

    Surface(
        shape = shape,
        color = color.copy(alpha = 0.16f),
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state == ApiConnectionState.Testing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 2.dp,
                    color = color
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

package com.ultra.sagemcom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MetricPill(label: String, value: String, color: Color, mod: Modifier = Modifier) {
    Card(
        modifier = mod,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11192E)),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color.copy(0.35f))
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Box(Modifier.size(8.dp).clip(CircleShape).background(color))
            }
            Spacer(Modifier.height(6.dp))
            Text(value, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun BandChip(label: String, selected: Boolean, color: Color, mod: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = mod.height(42.dp).clip(RoundedCornerShape(10.dp)).clickable { onClick() },
        color = if (selected) color.copy(0.25f) else Color(0xFF080D1A),
        border = BorderStroke(1.5.dp, if (selected) color else Color.White.copy(0.1f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) color else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

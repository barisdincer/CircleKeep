package com.barisdincer.circlekeep.ui.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.barisdincer.circlekeep.data.turkishInitials
import com.barisdincer.circlekeep.ui.theme.CircleTheme

/** Round avatar with Turkish-safe initials over a light/dark calibrated tone. */
@Composable
fun CircleAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    overrideContainer: Color? = null,
    overrideContent: Color? = null,
) {
    val tone = avatarToneFor(name, isDark = CircleTheme.extras.isDark)
    val container = overrideContainer ?: tone.container
    val content = overrideContent ?: tone.content
    val initials = name.turkishInitials(maxChars = 2).ifBlank { "?" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.36f).sp,
            color = content,
        )
    }
}

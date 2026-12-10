package com.barisdincer.circlekeep.ui.design

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.ui.graphics.vector.ImageVector
import com.barisdincer.circlekeep.data.DefaultContactTypes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val turkishLocale = Locale.forLanguageTag("tr-TR")

fun formatShortDate(timestamp: Long): String {
    return SimpleDateFormat("d MMM yyyy", turkishLocale).format(Date(timestamp))
}

fun formatTodayHeaderDate(timestamp: Long): String {
    return SimpleDateFormat("d MMMM, EEEE", turkishLocale).format(Date(timestamp))
}

fun contactTypeIcon(typeKey: String): ImageVector = when (typeKey) {
    DefaultContactTypes.CALL -> Icons.Outlined.Call
    DefaultContactTypes.MESSAGE -> Icons.Outlined.ChatBubbleOutline
    DefaultContactTypes.MEETING -> Icons.Outlined.Groups
    else -> Icons.Outlined.Handshake
}

package com.cornellappdev.score.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.cornellappdev.score.auth.AuthUser

fun AuthUser.toWelcomeName(): String? =
    name.trim()
        .split(Regex("\\s+"))
        .firstOrNull()
        ?.takeIf { it.isNotBlank() }


fun welcomeBannerText(greeting: String, name: String?): AnnotatedString = buildAnnotatedString {
    append(greeting)
    if (name.isNullOrBlank()) {
        append("!")
    } else {
        append(" ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append("$name!")
        }
    }
}
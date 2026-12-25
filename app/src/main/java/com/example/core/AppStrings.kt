package com.example.core

import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "ar" }

fun tr(ar: String, en: String, language: String): String = if (language == "en") en else ar

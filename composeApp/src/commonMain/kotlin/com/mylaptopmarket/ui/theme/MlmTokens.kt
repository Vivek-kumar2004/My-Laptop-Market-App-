package com.mylaptopmarket.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MlmTokens {
    val Brand = Color(0xFF0767D8)
    val BrandDeep = Color(0xFF17499C)
    val BrandSoft = Color(0xFFEDF3FF)
    val Verification = Color(0xFF0095F6)
    val Page = Color(0xFFF5F8FC)
    val PageDark = Color(0xFF0F172A)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceDark = Color(0xFF1E293B)
    val Ink = Color(0xFF172033)
    val InkDark = Color(0xFFF8FAFC)
    val Muted = Color(0xFF687786)
    val MutedDark = Color(0xFF94A3B8)
    val Line = Color(0xFFE0E6E9)
    val LineDark = Color(0xFF334155)
    val Success = Color(0xFF0F8A4B)
    val Warning = Color(0xFF9A5B00)
    val WarningBg = Color(0xFFFFF4E5)
    val Danger = Color(0xFFB42318)
    val DangerBg = Color(0xFFFFF1F0)
    val DangerBgDark = Color(0xFF3F1D1D)

    val Space4: Dp = 4.dp
    val Space8: Dp = 8.dp
    val Space12: Dp = 12.dp
    val Space16: Dp = 16.dp
    val Space20: Dp = 20.dp
    val Space24: Dp = 24.dp
    val Space32: Dp = 32.dp

    val Radius12: Dp = 12.dp
    val Radius16: Dp = 16.dp
    val IconSm: Dp = 18.dp
    val IconMd: Dp = 22.dp
    val Target: Dp = 48.dp
    val CardImage: Dp = 108.dp

    val MotionFast = 160
    val MotionBase = 220
    val MotionTab = 280

    val Title = 18.sp
    val Body = 14.sp
    val Meta = 12.sp
}

data class MlmPalette(
    val page: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val dangerBg: Color,
)

val MlmLightPalette = MlmPalette(
    page = MlmTokens.Page,
    surface = MlmTokens.Surface,
    ink = MlmTokens.Ink,
    muted = MlmTokens.Muted,
    line = MlmTokens.Line,
    dangerBg = MlmTokens.DangerBg,
)

val MlmDarkPalette = MlmPalette(
    page = MlmTokens.PageDark,
    surface = MlmTokens.SurfaceDark,
    ink = MlmTokens.InkDark,
    muted = MlmTokens.MutedDark,
    line = MlmTokens.LineDark,
    dangerBg = MlmTokens.DangerBgDark,
)

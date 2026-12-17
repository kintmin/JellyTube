package com.kintmin.presentation.designsystem.theme.color

import androidx.compose.material3.darkColorScheme
import com.kintmin.presentation.designsystem.theme.color.JellyTubePalette as P

internal val DarkColorScheme = darkColorScheme(
    primary = P.seaBlue10,
    onPrimary = P.white,
    primaryContainer = P.deepSea80,
    onPrimaryContainer = P.gray100,
    inversePrimary = P.seaBlue60,

    secondary = P.deepSea80,
    onSecondary = P.gray100,
    secondaryContainer = P.deepSea80,
    onSecondaryContainer = P.gray100,

    // 켜짐·재생 중 강조. primary 는 어두운 배경과 scrim 위에서 꺼짐보다 어둡게 보인다.
    tertiary = P.seaBlue60,
    onTertiary = P.deepSea100,
    tertiaryContainer = P.deepSea80,
    onTertiaryContainer = P.gray100,

    primaryFixed = P.seaBlue100,
    primaryFixedDim = P.seaBlue60,
    onPrimaryFixed = P.deepSea100,
    onPrimaryFixedVariant = P.deepSea80,
    secondaryFixed = P.seaBlue100,
    secondaryFixedDim = P.seaBlue60,
    onSecondaryFixed = P.deepSea100,
    onSecondaryFixedVariant = P.deepSea80,
    tertiaryFixed = P.seaBlue100,
    tertiaryFixedDim = P.seaBlue60,
    onTertiaryFixed = P.deepSea100,
    onTertiaryFixedVariant = P.deepSea80,

    background = P.dark80,
    onBackground = P.gray100,

    // 면은 높을수록 밝다. Lowest ≤ Dim ≤ surface ≤ Low ≤ Container ≤ High ≤ Highest ≤ Bright.
    surfaceContainerLowest = P.dark100,
    surfaceDim = P.dark80,
    surface = P.dark60,
    surfaceContainerLow = P.dark60,
    surfaceContainer = P.dark60,
    surfaceContainerHigh = P.dark60,
    surfaceContainerHighest = P.gray10,
    surfaceBright = P.gray10,
    surfaceVariant = P.deepSea80,
    surfaceTint = P.deepSea40,
    onSurface = P.gray100,
    onSurfaceVariant = P.gray60,

    inverseSurface = P.gray10,
    inverseOnSurface = P.gray100,

    scrim = P.dark100,

    error = P.bloodyRed80,
    onError = P.gray100,
    errorContainer = P.bloodyRed40,
    onErrorContainer = P.gray100,

    outline = P.gray40,
    outlineVariant = P.gray10,
)

internal val DarkJellyTubeColors = JellyTubeColors(
    contentSubtle = P.gray80,
    contentMuted = P.gray60,
    contentDisabled = P.gray40,
    contentFaint = P.gray40,

    outlineSubtle = P.gray20,
    emptyTrack = P.gray10,

    accentLight = P.seaBlue100,
    accentMid = P.seaBlue60,
    accentContent = P.seaBlue40,
    accentDeep = P.deepSea40,

    destructiveContent = P.softRed,

    selectedFill = P.gray100.copy(alpha = 0.08f),
    subtleFill = P.gray100.copy(alpha = 0.06f),

    overlayContent = P.white,
    overlayContentSecondary = P.white.copy(alpha = 0.85f),
    overlayContentMuted = P.white.copy(alpha = 0.6f),
    overlayContentFaint = P.white.copy(alpha = 0.3f),

    overlayScrimSoft = P.dark100.copy(alpha = 0.3f),
    overlayScrim = P.dark100.copy(alpha = 0.5f),
    overlayScrimStrong = P.dark100.copy(alpha = 0.72f),
)

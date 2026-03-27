package com.team45.mysustainablecity.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.team45.mysustainablecity.viewmodel.AppTheme

//private val DarkColorScheme = darkColorScheme(
//    primary = Purple80,
//    secondary = PurpleGrey80,
//    tertiary = Pink80
//)
//
//private val LightColorScheme = lightColorScheme(
//    primary = Purple40,
//    secondary = PurpleGrey40,
//    tertiary = Pink40

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1E8449),
    secondary = Color(0xFFDCEEE4), // Using secondary for dividers and whatnot
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3D4D5C),
    background = Color(0xFFE8F1EC),
    surfaceVariant = Color(0xFFF4F6F2)
)


    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */


private val BlueColorScheme = lightColorScheme(
    primary = Color(0xFF005e9c),
    secondary = Color(0xFF78A7C4),
    background = Color(0xFFC7CDDC),
    surface = Color(0xFFDDE0E1),
    onSurface = Color(0xFF212F3D),
    surfaceVariant = Color(0xFFF2F5F6)
)

private val DarkColorScheme = darkColorScheme(
    //primary = Color(0xFF501b80),
    secondary = Color(0xFF763AAD),
    primary = Color(0xFFAA96B9),
    background = Color(0xFF2F2F2F),
    surface = Color(0xFF343434),
    onSurface = Color(0xFFE1E1E1),
    surfaceVariant = Color(0xFF3A3A3A)
)


@Composable
fun MySustainableCityTheme(
    appTheme: AppTheme = AppTheme.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.SUSTAINABLE -> LightColorScheme
        AppTheme.BLUE -> BlueColorScheme
        AppTheme.DARK -> DarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}


//@Composable
//fun MySustainableCityTheme(
//    darkTheme: Boolean = isSystemInDarkTheme(),
//    // Dynamic color is available on Android 12+
//    dynamicColor: Boolean = false,
//    content: @Composable () -> Unit
//) {
//    val colorScheme = when {
//        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
//            val context = LocalContext.current
//            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
//        }
//
//        darkTheme -> DarkColorScheme
//        else -> LightColorScheme
//    }
//
//    MaterialTheme(
//        colorScheme = colorScheme,
//        typography = AppTypography,
//        content = content
//    )
//}
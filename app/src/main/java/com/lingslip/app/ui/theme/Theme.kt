package com.lingslip.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.io.File
import kotlin.math.abs

/** 三套主题家族。 */
enum class ThemeFamily(val label: String, val description: String) {
    QINGLING("青苓", "青衿习案，指下成笺"),
    MONET("莫奈", "印象派光色：睡莲、日出与鸢尾"),
    MACARON("马卡龙", "柔和明亮的低对比甜点色"),
    MORANDI("莫兰迪", "低饱和灰调，适合长时间记录")
}

@Immutable
data class ThemePreset(
    val id: String,
    val label: String,
    val family: ThemeFamily,
    val primaryHue: Float,
    val secondaryHue: Float,
    val tertiaryHue: Float,
    val saturation: Float,
    val dynamic: Boolean = false
) {
    /** 系统动态取色（仅 Android 12+ 可用）。 */
    val isDynamic: Boolean get() = dynamic
}

object Palettes {

    val qingling = ThemePreset("qingling", "青苓·初笺", ThemeFamily.QINGLING, 202f, 152f, 266f, 0.42f)

    /** 「青苓」系列：以图标三叶（浅蓝 / 淡绿 / 浅紫）的色相为家族基调。 */
    val qinglingSeries = listOf(
        qingling,
        ThemePreset("qingling_biluo", "青苓·碧落", ThemeFamily.QINGLING, 214f, 178f, 258f, 0.44f),
        ThemePreset("qingling_canglang", "青苓·沧浪", ThemeFamily.QINGLING, 192f, 166f, 244f, 0.46f),
        ThemePreset("qingling_yunshui", "青苓·云水", ThemeFamily.QINGLING, 186f, 158f, 232f, 0.28f),
        ThemePreset("qingling_zhuqing", "青苓·竹青", ThemeFamily.QINGLING, 168f, 142f, 204f, 0.36f),
        ThemePreset("qingling_cuiwei", "青苓·翠微", ThemeFamily.QINGLING, 146f, 120f, 196f, 0.38f),
        ThemePreset("qingling_songyan", "青苓·松烟", ThemeFamily.QINGLING, 228f, 206f, 168f, 0.28f),
        ThemePreset("qingling_daishan", "青苓·黛山", ThemeFamily.QINGLING, 252f, 214f, 290f, 0.34f),
        ThemePreset("qingling_ziyan", "青苓·紫烟", ThemeFamily.QINGLING, 274f, 304f, 204f, 0.40f),
        ThemePreset("qingling_xueqing", "青苓·雪青", ThemeFamily.QINGLING, 294f, 322f, 258f, 0.30f)
    )

    val monetDynamic = ThemePreset(
        id = "monet_dynamic",
        label = "莫奈·系统取色",
        family = ThemeFamily.MONET,
        primaryHue = 205f,
        secondaryHue = 260f,
        tertiaryHue = 170f,
        saturation = 0.40f,
        dynamic = true
    )

    val monet = listOf(
        ThemePreset("monet_waterlily", "莫奈·睡莲", ThemeFamily.MONET, 205f, 262f, 168f, 0.40f),
        ThemePreset("monet_sunrise", "莫奈·日出", ThemeFamily.MONET, 24f, 196f, 46f, 0.46f),
        ThemePreset("monet_iris", "莫奈·鸢尾", ThemeFamily.MONET, 268f, 322f, 198f, 0.38f),
        ThemePreset("monet_poppy", "莫奈·罂粟", ThemeFamily.MONET, 4f, 28f, 148f, 0.44f),
        ThemePreset("monet_lavender", "莫奈·薰衣草", ThemeFamily.MONET, 276f, 210f, 332f, 0.36f),
        ThemePreset("monet_garden", "莫奈·花园", ThemeFamily.MONET, 126f, 46f, 190f, 0.34f),
        ThemePreset("monet_coast", "莫奈·海岸", ThemeFamily.MONET, 192f, 224f, 40f, 0.42f),
        ThemePreset("monet_autumn", "莫奈·秋原", ThemeFamily.MONET, 36f, 12f, 92f, 0.40f),
        ThemePreset("monet_dusk", "莫奈·暮色", ThemeFamily.MONET, 308f, 250f, 18f, 0.34f),
        ThemePreset("monet_wheat", "莫奈·麦田", ThemeFamily.MONET, 48f, 158f, 24f, 0.44f)
    )

    val macaron = listOf(
        ThemePreset("macaron_sakura", "马卡龙·樱花", ThemeFamily.MACARON, 344f, 22f, 286f, 0.52f),
        ThemePreset("macaron_matcha", "马卡龙·抹茶", ThemeFamily.MACARON, 96f, 40f, 168f, 0.42f),
        ThemePreset("macaron_seasalt", "马卡龙·海盐", ThemeFamily.MACARON, 202f, 166f, 250f, 0.48f),
        ThemePreset("macaron_lavender", "马卡龙·薰衣草", ThemeFamily.MACARON, 266f, 296f, 202f, 0.46f),
        ThemePreset("macaron_peach", "马卡龙·蜜桃", ThemeFamily.MACARON, 16f, 336f, 48f, 0.54f),
        ThemePreset("macaron_mint", "马卡龙·薄荷", ThemeFamily.MACARON, 162f, 190f, 96f, 0.44f),
        ThemePreset("macaron_lemon", "马卡龙·柠檬", ThemeFamily.MACARON, 50f, 82f, 178f, 0.55f),
        ThemePreset("macaron_berry", "马卡龙·莓果", ThemeFamily.MACARON, 326f, 356f, 274f, 0.50f),
        ThemePreset("macaron_sky", "马卡龙·晴空", ThemeFamily.MACARON, 210f, 182f, 320f, 0.46f),
        ThemePreset("macaron_grape", "马卡龙·葡萄", ThemeFamily.MACARON, 284f, 244f, 344f, 0.44f)
    )

    val morandi = listOf(
        ThemePreset("morandi_sage", "莫兰迪·灰绿", ThemeFamily.MORANDI, 142f, 32f, 196f, 0.19f),
        ThemePreset("morandi_clay", "莫兰迪·陶土", ThemeFamily.MORANDI, 18f, 152f, 42f, 0.21f),
        ThemePreset("morandi_mist", "莫兰迪·雾蓝", ThemeFamily.MORANDI, 212f, 28f, 262f, 0.16f),
        ThemePreset("morandi_oat", "莫兰迪·燕麦", ThemeFamily.MORANDI, 38f, 20f, 120f, 0.18f),
        ThemePreset("morandi_stone", "莫兰迪·石灰", ThemeFamily.MORANDI, 220f, 40f, 168f, 0.13f),
        ThemePreset("morandi_olive", "莫兰迪·橄榄", ThemeFamily.MORANDI, 78f, 120f, 30f, 0.20f),
        ThemePreset("morandi_rosewood", "莫兰迪·檀木", ThemeFamily.MORANDI, 352f, 18f, 328f, 0.17f),
        ThemePreset("morandi_moss", "莫兰迪·苔藓", ThemeFamily.MORANDI, 108f, 150f, 60f, 0.18f),
        ThemePreset("morandi_ink", "莫兰迪·墨色", ThemeFamily.MORANDI, 236f, 220f, 40f, 0.14f),
        ThemePreset("morandi_sand", "莫兰迪·沙丘", ThemeFamily.MORANDI, 30f, 210f, 130f, 0.16f)
    )

    val all: List<ThemePreset> = qinglingSeries + monet + macaron + morandi
    val allWithDynamic: List<ThemePreset> = listOf(monetDynamic) + all

    fun byId(id: String?): ThemePreset =
        allWithDynamic.firstOrNull { it.id == id } ?: qingling

    fun familyOf(preset: ThemePreset): List<ThemePreset> = when (preset.family) {
        ThemeFamily.QINGLING -> qinglingSeries
        ThemeFamily.MONET -> listOf(monetDynamic) + monet
        ThemeFamily.MACARON -> macaron
        ThemeFamily.MORANDI -> morandi
    }
}

object ThemeColors {

    fun hsl(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = l - c / 2f
        val rgb = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Color(rgb.first + m, rgb.second + m, rgb.third + m)
    }

    fun lightScheme(p: ThemePreset): ColorScheme {
        val h = p.primaryHue
        val s = p.saturation
        val sec = p.secondaryHue
        val ter = p.tertiaryHue
        val scheme = lightColorScheme(
            primary = hsl(h, s, 0.38f),
            onPrimary = hsl(h, s * 0.15f, 0.99f),
            primaryContainer = hsl(h, s * 0.72f, 0.91f),
            onPrimaryContainer = hsl(h, s, 0.17f),
            inversePrimary = hsl(h, s * 0.8f, 0.78f),
            secondary = hsl(sec, s * 0.55f, 0.40f),
            onSecondary = hsl(sec, s * 0.15f, 0.99f),
            secondaryContainer = hsl(sec, s * 0.50f, 0.91f),
            onSecondaryContainer = hsl(sec, s * 0.60f, 0.18f),
            tertiary = hsl(ter, s * 0.55f, 0.40f),
            onTertiary = hsl(ter, s * 0.15f, 0.99f),
            tertiaryContainer = hsl(ter, s * 0.50f, 0.91f),
            onTertiaryContainer = hsl(ter, s * 0.60f, 0.18f),
            background = hsl(h, s * 0.20f, 0.975f),
            onBackground = hsl(h, s * 0.25f, 0.13f),
            surface = hsl(h, s * 0.20f, 0.975f),
            onSurface = hsl(h, s * 0.25f, 0.13f),
            surfaceVariant = hsl(h, s * 0.18f, 0.90f),
            onSurfaceVariant = hsl(h, s * 0.22f, 0.33f),
            surfaceTint = hsl(h, s, 0.38f),
            inverseSurface = hsl(h, s * 0.20f, 0.20f),
            inverseOnSurface = hsl(h, s * 0.10f, 0.95f),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
            outline = hsl(h, s * 0.15f, 0.50f),
            outlineVariant = hsl(h, s * 0.15f, 0.80f),
            scrim = Color.Black,
            surfaceBright = hsl(h, s * 0.15f, 0.985f),
            surfaceDim = hsl(h, s * 0.15f, 0.86f),
            surfaceContainerLowest = hsl(h, s * 0.10f, 0.995f),
            surfaceContainerLow = hsl(h, s * 0.16f, 0.965f),
            surfaceContainer = hsl(h, s * 0.16f, 0.945f),
            surfaceContainerHigh = hsl(h, s * 0.16f, 0.925f),
            surfaceContainerHighest = hsl(h, s * 0.16f, 0.905f)
        )
        if (p.id == "qingling") return scheme.copy(
            primary = Color(0xFF417894), onPrimary = Color.White,
            primaryContainer = Color(0xFFCDE7F5), onPrimaryContainer = Color(0xFF0C2F42),
            secondary = Color(0xFF5F8F79), secondaryContainer = Color(0xFFD6EADD), onSecondaryContainer = Color(0xFF12291F),
            tertiary = Color(0xFF7E74A8), tertiaryContainer = Color(0xFFE5DEF6), onTertiaryContainer = Color(0xFF221A3A),
            background = Color(0xFFF6FAFC), surface = Color(0xFFFBFDFE),
            surfaceVariant = Color(0xFFE3EDF2), onSurfaceVariant = Color(0xFF44555F),
            surfaceContainerLow = Color(0xFFF1F7FA), surfaceContainer = Color(0xFFEAF2F6),
            outline = Color(0xFF7A8B96), outlineVariant = Color(0xFFC9D6DE)
        )
        // 绿色相主色在 38% 明度下白字对比度略低于 4.5，压暗 2% 以满足 WCAG AA。
        if (p.id == "qingling_zhuqing") return scheme.copy(primary = Color(0xFF3B7D70), onPrimary = Color.White)
        if (p.id == "qingling_cuiwei") return scheme.copy(primary = Color(0xFF397F57), onPrimary = Color.White)
        return scheme
    }

    fun darkScheme(p: ThemePreset): ColorScheme {
        val h = p.primaryHue
        val s = p.saturation
        val sec = p.secondaryHue
        val ter = p.tertiaryHue
        val scheme = darkColorScheme(
            primary = hsl(h, s * 0.75f, 0.80f),
            onPrimary = hsl(h, s, 0.18f),
            primaryContainer = hsl(h, s * 0.62f, 0.32f),
            onPrimaryContainer = hsl(h, s * 0.55f, 0.92f),
            inversePrimary = hsl(h, s, 0.40f),
            secondary = hsl(sec, s * 0.55f, 0.80f),
            onSecondary = hsl(sec, s, 0.18f),
            secondaryContainer = hsl(sec, s * 0.45f, 0.30f),
            onSecondaryContainer = hsl(sec, s * 0.50f, 0.92f),
            tertiary = hsl(ter, s * 0.55f, 0.80f),
            onTertiary = hsl(ter, s, 0.18f),
            tertiaryContainer = hsl(ter, s * 0.45f, 0.30f),
            onTertiaryContainer = hsl(ter, s * 0.50f, 0.92f),
            background = hsl(h, s * 0.30f, 0.065f),
            onBackground = hsl(h, s * 0.10f, 0.92f),
            surface = hsl(h, s * 0.25f, 0.085f),
            onSurface = hsl(h, s * 0.10f, 0.92f),
            surfaceVariant = hsl(h, s * 0.16f, 0.24f),
            onSurfaceVariant = hsl(h, s * 0.12f, 0.80f),
            surfaceTint = hsl(h, s * 0.75f, 0.80f),
            inverseSurface = hsl(h, s * 0.10f, 0.92f),
            inverseOnSurface = hsl(h, s * 0.20f, 0.18f),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF8C1D18),
            onErrorContainer = Color(0xFFF9DEDC),
            outline = hsl(h, s * 0.10f, 0.58f),
            outlineVariant = hsl(h, s * 0.10f, 0.30f),
            scrim = Color.Black,
            surfaceBright = hsl(h, s * 0.14f, 0.17f),
            surfaceDim = hsl(h, s * 0.14f, 0.055f),
            surfaceContainerLowest = hsl(h, s * 0.14f, 0.04f),
            surfaceContainerLow = hsl(h, s * 0.14f, 0.10f),
            surfaceContainer = hsl(h, s * 0.14f, 0.12f),
            surfaceContainerHigh = hsl(h, s * 0.14f, 0.17f),
            surfaceContainerHighest = hsl(h, s * 0.14f, 0.22f)
        )
        if (p.id == "qingling") return scheme.copy(
            primary = Color(0xFFA8CFE6), onPrimary = Color(0xFF0A2837),
            primaryContainer = Color(0xFF2A5064), onPrimaryContainer = Color(0xFFCDE7F5),
            secondary = Color(0xFFA9CDBB), secondaryContainer = Color(0xFF2C4A3B), onSecondaryContainer = Color(0xFFD6EADD),
            tertiary = Color(0xFFC9C0E8), tertiaryContainer = Color(0xFF433A66), onTertiaryContainer = Color(0xFFE5DEF6),
            background = Color(0xFF0D1418), surface = Color(0xFF111A1F),
            surfaceVariant = Color(0xFF24343D), onSurfaceVariant = Color(0xFFBCCCD5),
            surfaceContainerLow = Color(0xFF16232A), surfaceContainer = Color(0xFF182831),
            outline = Color(0xFF8FA3AD), outlineVariant = Color(0xFF3A4C56)
        )
        return scheme
    }
}

/** 根据文件路径构建字体族（本地导入的 TTF/OTF）。 */
fun fontFamilyOf(file: File?): FontFamily? {
    if (file == null || !file.exists() || file.length() == 0L) return null
    return try {
        FontFamily(
            Font(file, FontWeight.Normal),
            Font(file, FontWeight.Medium),
            Font(file, FontWeight.SemiBold),
            Font(file, FontWeight.Bold)
        )
    } catch (t: Throwable) {
        null
    }
}

private fun androidx.compose.ui.text.TextStyle.restyled(
    family: FontFamily?,
    scale: Float
) = copy(
    fontFamily = family,
    fontSize = fontSize * scale,
    lineHeight = lineHeight * scale
)

private fun typographyFor(family: FontFamily?, scale: Float = 1f): Typography {
    val base = Typography()
    val safe = scale.coerceIn(0.7f, 1.6f)
    return Typography(
        displayLarge = base.displayLarge.restyled(family, safe),
        displayMedium = base.displayMedium.restyled(family, safe),
        displaySmall = base.displaySmall.restyled(family, safe),
        headlineLarge = base.headlineLarge.restyled(family, safe),
        headlineMedium = base.headlineMedium.restyled(family, safe),
        headlineSmall = base.headlineSmall.restyled(family, safe),
        titleLarge = base.titleLarge.restyled(family, safe),
        titleMedium = base.titleMedium.restyled(family, safe),
        titleSmall = base.titleSmall.restyled(family, safe),
        bodyLarge = base.bodyLarge.restyled(family, safe),
        bodyMedium = base.bodyMedium.restyled(family, safe),
        bodySmall = base.bodySmall.restyled(family, safe),
        labelLarge = base.labelLarge.restyled(family, safe),
        labelMedium = base.labelMedium.restyled(family, safe),
        labelSmall = base.labelSmall.restyled(family, safe)
    )
}

@Composable
fun LingSlipTheme(
    preset: ThemePreset = Palettes.monet.first(),
    darkTheme: Boolean = isSystemInDarkTheme(),
    fontFamily: FontFamily? = null,
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme: ColorScheme = when {
        preset.isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> ThemeColors.darkScheme(preset)
        else -> ThemeColors.lightScheme(preset)
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = typographyFor(fontFamily, fontScale),
        content = content
    )
}

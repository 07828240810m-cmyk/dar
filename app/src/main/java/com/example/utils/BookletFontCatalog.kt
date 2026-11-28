package com.example.utils

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

data class BookletFontEntry(
    val id: String,
    val displayName: String,
    val isArabic: Boolean,
    val resId: Int,
    val defaultWeight: Int,
    val weightLabelAr: String
)

object BookletFontCatalog {

    // 50 Arabic Font Presets (covering Almarai multi-thickness + 34 Google Arabic TTFs + varied bold weights)
    val arabicFonts: List<BookletFontEntry> = listOf(
        BookletFontEntry("ar_almarai_regular", "المراعي - عادي (Almarai 400)", true, R.font.almarai, 400, "عادي"),
        BookletFontEntry("ar_almarai_medium", "المراعي - متوسط (Almarai 500)", true, R.font.almarai, 500, "متوسط"),
        BookletFontEntry("ar_almarai_bold", "المراعي - عريض (Almarai 700)", true, R.font.almarai, 700, "عريض"),
        BookletFontEntry("ar_almarai_extrabold", "المراعي - عريض جداً (Almarai 900)", true, R.font.almarai, 900, "سميك جداً"),

        BookletFontEntry("ar_cairo_regular", "القاهرة - عادي (Cairo 400)", true, R.font.cairo, 400, "عادي"),
        BookletFontEntry("ar_cairo_bold", "القاهرة - عريض (Cairo 700)", true, R.font.cairo, 700, "عريض"),
        BookletFontEntry("ar_cairo_black", "القاهرة - أسود سميك (Cairo 900)", true, R.font.cairo, 900, "سميك جداً"),

        BookletFontEntry("ar_tajawal_regular", "تجوال - عادي (Tajawal 400)", true, R.font.tajawal, 400, "عادي"),
        BookletFontEntry("ar_tajawal_bold", "تجوال - عريض (Tajawal 700)", true, R.font.tajawal, 700, "عريض"),
        BookletFontEntry("ar_tajawal_heavy", "تجوال - سميك (Tajawal 800)", true, R.font.tajawal, 800, "عريض ثقيل"),

        BookletFontEntry("ar_alexandria_bold", "الإسكندرية - عريض (Alexandria 700)", true, R.font.alexandria, 700, "عريض"),
        BookletFontEntry("ar_alexandria_black", "الإسكندرية - سميك (Alexandria 900)", true, R.font.alexandria, 900, "سميك جداً"),

        BookletFontEntry("ar_ibm_medium", "IBM Plex عربي - متوسط", true, R.font.ibm_plex_sans_arabic, 500, "متوسط"),
        BookletFontEntry("ar_ibm_bold", "IBM Plex عربي - عريض", true, R.font.ibm_plex_sans_arabic, 700, "عريض"),

        BookletFontEntry("ar_readex_semi", "ريديكس برو - شبه عريض", true, R.font.readex_pro, 600, "شبه عريض"),
        BookletFontEntry("ar_readex_bold", "ريديكس برو - عريض", true, R.font.readex_pro, 700, "عريض"),

        BookletFontEntry("ar_noto_kufi_med", "نوتو كوفي - متوسط", true, R.font.noto_kufi_arabic, 500, "متوسط"),
        BookletFontEntry("ar_noto_kufi_bold", "نوتو كوفي - عريض", true, R.font.noto_kufi_arabic, 800, "عريض ثقيل"),

        BookletFontEntry("ar_noto_sans_med", "نوتو سانس عربي - متوسط", true, R.font.noto_sans_arabic, 500, "متوسط"),
        BookletFontEntry("ar_noto_sans_bold", "نوتو سانس عربي - عريض", true, R.font.noto_sans_arabic, 800, "عريض ثقيل"),

        BookletFontEntry("ar_noto_naskh_reg", "نوتو نسخ - عادي", true, R.font.noto_naskh_arabic, 400, "عادي"),
        BookletFontEntry("ar_noto_naskh_bold", "نوتو نسخ - عريض", true, R.font.noto_naskh_arabic, 700, "عريض"),

        BookletFontEntry("ar_changa_bold", "تشانغا - عريض (Changa 700)", true, R.font.changa, 700, "عريض"),
        BookletFontEntry("ar_changa_heavy", "تشانغا - سميك (Changa 800)", true, R.font.changa, 800, "عريض ثقيل"),

        BookletFontEntry("ar_el_messiri_semi", "المسيري - شبه عريض", true, R.font.el_messiri, 600, "شبه عريض"),
        BookletFontEntry("ar_el_messiri_bold", "المسيري - عريض", true, R.font.el_messiri, 700, "عريض"),

        BookletFontEntry("ar_mada_bold", "مدى - عريض (Mada 700)", true, R.font.mada, 700, "عريض"),
        BookletFontEntry("ar_mada_black", "مدى - أسود سميك (Mada 900)", true, R.font.mada, 900, "سميك جداً"),

        BookletFontEntry("ar_baloo_bold", "بالو بهيجان - عريض", true, R.font.baloo_bhaijaan_2, 700, "عريض"),
        BookletFontEntry("ar_baloo_heavy", "بالو بهيجان - سميك", true, R.font.baloo_bhaijaan_2, 800, "عريض ثقيل"),

        BookletFontEntry("ar_kufam_semi", "كوفام - شبه عريض", true, R.font.kufam, 600, "شبه عريض"),
        BookletFontEntry("ar_kufam_bold", "كوفام - عريض", true, R.font.kufam, 700, "عريض"),

        BookletFontEntry("ar_amiri_reg", "أميري نسخي - عادي", true, R.font.amiri, 400, "عادي"),
        BookletFontEntry("ar_amiri_bold", "أميري نسخي - عريض", true, R.font.amiri, 700, "عريض"),

        BookletFontEntry("ar_rubik_bold", "روبيك عربي - عريض", true, R.font.rubik, 700, "عريض"),
        BookletFontEntry("ar_rubik_black", "روبيك عربي - سميك", true, R.font.rubik, 900, "سميك جداً"),

        BookletFontEntry("ar_amiri_quran", "أميري قرآن - تراثي", true, R.font.amiri_quran, 700, "عريض"),
        BookletFontEntry("ar_aref_ruqaa", "عارف رقعة - عريض", true, R.font.aref_ruqaa, 700, "عريض"),
        BookletFontEntry("ar_cairo_play", "القاهرة بلاي - زخرفي", true, R.font.cairo_play, 700, "عريض"),
        BookletFontEntry("ar_harmattan", "هارماتان - عريض", true, R.font.harmattan, 700, "عريض"),
        BookletFontEntry("ar_jomhuria", "الجمهورية - عناوين ضخمة", true, R.font.jomhuria, 700, "ضخم"),
        BookletFontEntry("ar_katibeh", "كتيبة - عريض كلاسيكي", true, R.font.katibeh, 700, "عريض"),
        BookletFontEntry("ar_lalezar", "لاله زار - عريض بارز", true, R.font.lalezar, 800, "سميك جداً"),
        BookletFontEntry("ar_lateef", "لطيف - واضح عريض", true, R.font.lateef, 700, "عريض"),
        BookletFontEntry("ar_lemonada", "ليمونادة - حديث عريض", true, R.font.lemonada, 700, "عريض"),
        BookletFontEntry("ar_marhey", "مرحي - إبداعي عريض", true, R.font.marhey, 700, "عريض"),
        BookletFontEntry("ar_markazi", "مركزي - عريض متوازن", true, R.font.markazi_text, 700, "عريض"),
        BookletFontEntry("ar_mirza", "ميرزا - نسخي عريض", true, R.font.mirza, 700, "عريض"),
        BookletFontEntry("ar_rakkas", "رقاص - عناوين بارزة", true, R.font.rakkas, 800, "عريض ثقيل"),
        BookletFontEntry("ar_reem_kufi", "ريم كوفي - هندسي عريض", true, R.font.reem_kufi, 700, "عريض")
    )

    // 10 English & Scientific Font Presets
    val englishFonts: List<BookletFontEntry> = listOf(
        BookletFontEntry("en_inter_bold", "Inter Bold (عصري واضح)", false, R.font.inter, 700, "Bold"),
        BookletFontEntry("en_roboto_bold", "Roboto Bold (قياسي)", false, R.font.roboto, 700, "Bold"),
        BookletFontEntry("en_montserrat_bold", "Montserrat ExtraBold", false, R.font.montserrat, 800, "ExtraBold"),
        BookletFontEntry("en_opensans_bold", "Open Sans SemiBold", false, R.font.open_sans, 600, "SemiBold"),
        BookletFontEntry("en_poppins_bold", "Poppins Bold", false, R.font.poppins, 700, "Bold"),
        BookletFontEntry("en_playfair_bold", "Playfair Display Bold", false, R.font.playfair_display, 700, "Bold"),
        BookletFontEntry("en_lora_bold", "Lora Bold (أدبي)", false, R.font.lora, 700, "Bold"),
        BookletFontEntry("en_merriweather_bold", "Merriweather Bold", false, R.font.merriweather, 700, "Bold"),
        BookletFontEntry("en_jetbrains_bold", "JetBrains Mono Bold (علمي/برمجي)", false, R.font.jetbrains_mono, 700, "Bold"),
        BookletFontEntry("en_oswald_bold", "Oswald Bold (عناوين)", false, R.font.oswald, 700, "Bold")
    )

    val allBuiltInFonts: List<BookletFontEntry> = arabicFonts + englishFonts

    fun findById(fontId: String): BookletFontEntry {
        return allBuiltInFonts.firstOrNull { it.id == fontId } ?: arabicFonts[2]
    }

    fun composeWeightFromLevel(level: Int): FontWeight {
        return when {
            level <= 350 -> FontWeight.Light
            level <= 450 -> FontWeight.Normal
            level <= 550 -> FontWeight.Medium
            level <= 650 -> FontWeight.SemiBold
            level <= 750 -> FontWeight.Bold
            level <= 850 -> FontWeight.ExtraBold
            else -> FontWeight.Black
        }
    }

    fun resolveComposeFontFamily(
        context: Context,
        fontId: String,
        customFontFileName: String = "",
        weightLevel: Int = 700
    ): FontFamily {
        if (customFontFileName.isNotBlank()) {
            val file = customFontFile(context, customFontFileName)
            if (file.exists() && file.length() > 100L) {
                return runCatching {
                    FontFamily(Font(file, composeWeightFromLevel(weightLevel)))
                }.getOrElse {
                    val entry = findById(fontId)
                    FontFamily(Font(entry.resId, composeWeightFromLevel(weightLevel)))
                }
            }
        }
        val entry = findById(fontId)
        val weight = composeWeightFromLevel(weightLevel)
        return FontFamily(Font(entry.resId, weight))
    }

    fun resolveAndroidTypeface(
        context: Context,
        fontId: String,
        customFontFileName: String = "",
        weightLevel: Int = 700
    ): Typeface {
        val base = if (customFontFileName.isNotBlank()) {
            val f = customFontFile(context, customFontFileName)
            if (f.exists()) runCatching { Typeface.createFromFile(f) }.getOrNull() else null
        } else {
            null
        } ?: run {
            val entry = findById(fontId)
            runCatching { ResourcesCompat.getFont(context, entry.resId) }.getOrNull() ?: Typeface.DEFAULT
        }
        return if (weightLevel >= 650) {
            Typeface.create(base, Typeface.BOLD)
        } else {
            base
        }
    }

    fun customFontsDir(context: Context): File =
        File(context.filesDir, "booklet_designer/fonts").apply { mkdirs() }

    fun customFontFile(context: Context, fileName: String): File =
        File(customFontsDir(context), fileName)

    fun listCustomFontFiles(context: Context): List<File> =
        customFontsDir(context).listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".ttf", true) || it.name.endsWith(".otf", true)) }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()

    fun importCustomFontUri(context: Context, uri: Uri, displayName: String): String? {
        val cleanBase = displayName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "custom_font" }
        val ext = if (displayName.lowercase().endsWith(".otf")) ".otf" else ".ttf"
        val outName = "${cleanBase}_${System.currentTimeMillis() % 10000}$ext"
        return runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size < 128 || bytes.size > 15_000_000) return null
            val outFile = customFontFile(context, outName)
            FileOutputStream(outFile).use { it.write(bytes) }
            // Verify Android can parse it as Typeface
            Typeface.createFromFile(outFile)
            outName
        }.getOrNull()
    }
}

package com.aistudio.i2universe.domain

import android.icu.text.DateFormat
import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

fun pickText(
    lang: LanguageCode,
    en: String,
    fr: String = en,
    darija: String = en,
    ar: String = darija
): String = when (lang) {
    LanguageCode.EN -> en
    LanguageCode.FR -> fr.ifBlank { en }
    LanguageCode.DARIJA -> darija.ifBlank { en }
    LanguageCode.AR -> ar.ifBlank { darija.ifBlank { en } }
}

fun formatTimeInZone(zoneId: String, lang: LanguageCode): String {
    return try {
        val z = ZoneId.of(zoneId)
        val locale = when (lang) {
            LanguageCode.FR -> Locale.FRENCH
            LanguageCode.AR -> Locale.forLanguageTag("ar-MA")
            else -> Locale.UK
        }
        ZonedDateTime.now(z).format(DateTimeFormatter.ofPattern("HH:mm", locale))
    } catch (_: Exception) {
        ZonedDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    }
}

data class DualCalendarLabel(
    val gregorian: String,
    val hijri: String
)

fun formatDualCalendarDate(dateMillis: Long = System.currentTimeMillis(), lang: LanguageCode): DualCalendarLabel {
    val locale = when (lang) {
        LanguageCode.FR -> Locale.FRENCH
        LanguageCode.AR -> Locale.forLanguageTag("ar-MA")
        else -> Locale.UK
    }
    val greg = ZonedDateTime.ofInstant(Instant.ofEpochMilli(dateMillis), ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale))

    val hijri = try {
        val uLocale = if (lang == LanguageCode.AR) {
            ULocale("ar_SA@calendar=islamic-umalqura")
        } else {
            ULocale("en_US@calendar=islamic-umalqura")
        }
        val cal = IslamicCalendar(uLocale)
        cal.timeInMillis = dateMillis
        val df = DateFormat.getDateInstance(DateFormat.LONG, uLocale)
        df.calendar = cal
        df.format(Date(dateMillis))
    } catch (_: Exception) {
        ""
    }
    return DualCalendarLabel(gregorian = greg, hijri = hijri)
}

fun formatCurrencyAmount(amount: Double, currency: String): String = when (currency) {
    "MAD" -> "${amount.toInt()} MAD"
    "EUR" -> String.format(Locale.US, "%.2f €", amount)
    else -> String.format(Locale.US, "$%.2f", amount)
}

data class UiCopy(
    val brand: String,
    val slogan: String,
    val navHome: String,
    val navChat: String,
    val navPlay: String,
    val navLife: String,
    val navPlanner: String,
    val navProfile: String,
    val welcomeBack: String,
    val openChapter: String,
    val continueQuiz: String,
    val viewReport: String,
    val waitingLabel: String,
    val saveAnswer: String,
    val skipQuestion: String,
    val finishChapter: String,
    val waitingHeading: String,
    val waitingDesc: String,
    val backToJourney: String,
    val similarityScore: String,
    val predictionAccuracy: String
)

fun uiCopyFor(lang: LanguageCode): UiCopy = when (lang) {
    LanguageCode.EN -> UiCopy(
        brand = "I² Universe",
        slogan = "Two personalities. One story. Infinite discoveries.",
        navHome = "Home",
        navChat = "Chat",
        navPlay = "Play",
        navLife = "Our Life",
        navPlanner = "Planner",
        navProfile = "Care",
        welcomeBack = "Welcome back",
        openChapter = "Start Chapter",
        continueQuiz = "Continue",
        viewReport = "View Comparison",
        waitingLabel = "Waiting for Partner",
        saveAnswer = "Save & Continue",
        skipQuestion = "Skip question",
        finishChapter = "Finish Chapter",
        waitingHeading = "Sealed & Waiting",
        waitingDesc = "Your answers are safely tucked away. Once your partner finishes too, the full comparison and the next chapter will unlock together.",
        backToJourney = "Back to Play",
        similarityScore = "Similarity",
        predictionAccuracy = "Predictions"
    )
    LanguageCode.FR -> UiCopy(
        brand = "I² Universe",
        slogan = "Deux personnalités. Une histoire. Des découvertes infinies.",
        navHome = "Accueil",
        navChat = "Messages",
        navPlay = "Jouer",
        navLife = "Notre Vie",
        navPlanner = "Agenda",
        navProfile = "Soin",
        welcomeBack = "Bon retour",
        openChapter = "Commencer",
        continueQuiz = "Continuer",
        viewReport = "Voir le bilan",
        waitingLabel = "En attente",
        saveAnswer = "Enregistrer",
        skipQuestion = "Passer",
        finishChapter = "Terminer",
        waitingHeading = "Scellé avec tendresse",
        waitingDesc = "Tes réponses sont bien gardées. Dès que ton partenaire termine, les résultats et le chapitre suivant s'ouvriront.",
        backToJourney = "Retour",
        similarityScore = "Complicité",
        predictionAccuracy = "Prédictions"
    )
    LanguageCode.AR -> UiCopy(
        brand = "I² Universe",
        slogan = "شخصيتان. قصة واحدة. اكتشافات لا تنتهي.",
        navHome = "الرئيسية",
        navChat = "المحادثة",
        navPlay = "العب",
        navLife = "حياتنا",
        navPlanner = "المخطط",
        navProfile = "العناية",
        welcomeBack = "مرحبا بعودتك",
        openChapter = "ابدأ الفصل",
        continueQuiz = "تابع",
        viewReport = "عرض المقارنة",
        waitingLabel = "في انتظار الشريك",
        saveAnswer = "حفظ ومتابعة",
        skipQuestion = "تخطي",
        finishChapter = "إنهاء الفصل",
        waitingHeading = "محفوظ وفي الانتظار",
        waitingDesc = "إجاباتك محفوظة بأمان. بمجرد أن ينتهي شريكك، ستظهر المقارنة والفصل التالي معا.",
        backToJourney = "العودة",
        similarityScore = "التشابه",
        predictionAccuracy = "التوقعات"
    )
    LanguageCode.DARIJA -> UiCopy(
        brand = "I² Universe",
        slogan = "Jouj chakhssiyat. Qissa wahda. Iktichafat bla hdoud.",
        navHome = "Dar",
        navChat = "Chatt",
        navPlay = "L3ab",
        navLife = "Hayatna",
        navPlanner = "Blanat",
        navProfile = "Raha",
        welcomeBack = "Marhba bik",
        openChapter = "Bda l-Fassl",
        continueQuiz = "Kammel",
        viewReport = "Chouf N-Nata2ij",
        waitingLabel = "Kantsennaw",
        saveAnswer = "Hfed w Zid",
        skipQuestion = "Fawt",
        finishChapter = "Khattam",
        waitingHeading = "Mkhazzi b Aman",
        waitingDesc = "Ajwibtek mkhabyin b aman. Awel ma yssali charik dyalk, ghanfta7o n-nata2ij w l-fassl j-jay.",
        backToJourney = "Rja3",
        similarityScore = "Tachaboh",
        predictionAccuracy = "Tawaqo3at"
    )
}

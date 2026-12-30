package com.darkkaiser.kanadeck.data.model

enum class KanaScript {
    HIRAGANA,
    KATAKANA
}

enum class KanaCategory {
    SEION,
    DAKUON_HANDAKUON,
    YOON
}

enum class KanaRow(
    val hiraganaLabel: String,
    val katakanaLabel: String,
    val romajiLabel: String
) {
    A("あ", "ア", "a"),
    KA("か", "カ", "ka"),
    SA("さ", "サ", "sa"),
    TA("た", "タ", "ta"),
    NA("な", "ナ", "na"),
    HA("は", "ハ", "ha"),
    MA("ま", "マ", "ma"),
    YA("や", "ヤ", "ya"),
    RA("ら", "ラ", "ra"),
    WA("わ", "ワ", "wa")
}

data class KanaCharacter(
    val id: Int,
    val hiragana: String,
    val katakana: String,
    val koreanReading: String,
    val romaji: String,
    val category: KanaCategory,
    val row: KanaRow,
    val chartRowKey: String,
    val columnIndex: Int,
    val disambiguationHintKo: String? = null,
    val disambiguationHintEn: String? = null
) {
    fun textFor(script: KanaScript): String = when (script) {
        KanaScript.HIRAGANA -> hiragana
        KanaScript.KATAKANA -> katakana
    }

    fun formattedReading(isKoreanLocale: Boolean): String = if (isKoreanLocale) {
        "$koreanReading · $romaji"
    } else {
        romaji
    }

    fun disambiguationHint(isKoreanLocale: Boolean): String? = if (isKoreanLocale) {
        disambiguationHintKo
    } else {
        disambiguationHintEn
    }
}

data class KanaProgress(
    val characterId: Int,
    val isBookmarked: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val needsReview: Boolean = false,
    val lastStudiedAt: Long = 0L
) {
    val totalAttempts: Int get() = correctCount + wrongCount
    val accuracyPercent: Int
        get() = if (totalAttempts == 0) 0 else ((correctCount * 100f) / totalAttempts).toInt()
}

data class KanaItemWithProgress(
    val character: KanaCharacter,
    val progress: KanaProgress = KanaProgress(characterId = character.id)
)

enum class ReviewFilterMode {
    ALL,
    BOOKMARKED,
    WEAK
}

data class StudyFilter(
    val includeHiragana: Boolean = true,
    val includeKatakana: Boolean = true,
    val includeSeion: Boolean = true,
    val includeDakuonHandakuon: Boolean = true,
    val includeYoon: Boolean = false,
    val selectedRows: Set<KanaRow> = KanaRow.entries.toSet(),
    val reviewFilterMode: ReviewFilterMode = ReviewFilterMode.ALL
) {
    val hasAnyScript: Boolean get() = includeHiragana || includeKatakana
    val hasAnyCategory: Boolean get() = includeSeion || includeDakuonHandakuon || includeYoon
    val isAllRowsSelected: Boolean get() = selectedRows.size == KanaRow.entries.size

    fun enabledScripts(): List<KanaScript> = buildList {
        if (includeHiragana) add(KanaScript.HIRAGANA)
        if (includeKatakana) add(KanaScript.KATAKANA)
    }

    fun enabledCategories(): Set<KanaCategory> = buildSet {
        if (includeSeion) add(KanaCategory.SEION)
        if (includeDakuonHandakuon) add(KanaCategory.DAKUON_HANDAKUON)
        if (includeYoon) add(KanaCategory.YOON)
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class KanaFontStyle {
    SERIF,
    SANS_SERIF
}

enum class TtsSpeechRate(val rate: Float) {
    SLOW(0.7f),
    NORMAL(0.92f),
    FAST(1.15f)
}

enum class ChartDisplayMode {
    HIRAGANA,
    KATAKANA,
    BOTH
}

data class UserPreferences(
    val studyFilter: StudyFilter = StudyFilter(),
    val alwaysShowReading: Boolean = false,
    val vibrateOnCardChange: Boolean = true,
    val autoPlayTts: Boolean = false,
    val showCardNavButtons: Boolean = true,
    val autoPlayQuizTts: Boolean = false,
    val autoAdvanceQuizOnCorrect: Boolean = false,
    val fontStyle: KanaFontStyle = KanaFontStyle.SERIF,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val ttsSpeechRate: TtsSpeechRate = TtsSpeechRate.NORMAL,
    val chartDisplayMode: ChartDisplayMode = ChartDisplayMode.HIRAGANA,
    val lastQuizType: QuizType = QuizType.KANA_TO_READING,
    val lastQuizSource: QuizSource = QuizSource.CURRENT_FILTER,
    val lastQuizQuestionCount: Int? = 10
)

enum class QuizType {
    KANA_TO_READING,
    READING_TO_KANA,
    LISTENING_TO_KANA
}

enum class QuizSource {
    CURRENT_FILTER,
    WEAK_ONLY,
    BOOKMARKED_ONLY
}

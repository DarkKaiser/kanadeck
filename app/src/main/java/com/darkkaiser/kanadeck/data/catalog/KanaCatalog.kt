package com.darkkaiser.kanadeck.data.catalog

import com.darkkaiser.kanadeck.data.model.KanaCategory
import com.darkkaiser.kanadeck.data.model.KanaCharacter
import com.darkkaiser.kanadeck.data.model.KanaRow

object KanaCatalog {

    val allCharacters: List<KanaCharacter> = listOf(
        // ===== 청음 (Seion / Gojuon: 46자) =====
        // あ행
        KanaCharacter(1, "あ", "ア", "아", "a", KanaCategory.SEION, KanaRow.A, "a", 0),
        KanaCharacter(2, "い", "イ", "이", "i", KanaCategory.SEION, KanaRow.A, "a", 1),
        KanaCharacter(3, "う", "ウ", "우", "u", KanaCategory.SEION, KanaRow.A, "a", 2),
        KanaCharacter(4, "え", "エ", "에", "e", KanaCategory.SEION, KanaRow.A, "a", 3),
        KanaCharacter(5, "お", "オ", "오", "o", KanaCategory.SEION, KanaRow.A, "a", 4),

        // か행
        KanaCharacter(6, "か", "カ", "카", "ka", KanaCategory.SEION, KanaRow.KA, "ka", 0),
        KanaCharacter(7, "き", "キ", "키", "ki", KanaCategory.SEION, KanaRow.KA, "ka", 1),
        KanaCharacter(8, "く", "ク", "쿠", "ku", KanaCategory.SEION, KanaRow.KA, "ka", 2),
        KanaCharacter(9, "け", "ケ", "케", "ke", KanaCategory.SEION, KanaRow.KA, "ka", 3),
        KanaCharacter(10, "こ", "コ", "코", "ko", KanaCategory.SEION, KanaRow.KA, "ka", 4),

        // さ행
        KanaCharacter(11, "さ", "サ", "사", "sa", KanaCategory.SEION, KanaRow.SA, "sa", 0),
        KanaCharacter(12, "し", "シ", "시", "shi", KanaCategory.SEION, KanaRow.SA, "sa", 1),
        KanaCharacter(13, "す", "ス", "스", "su", KanaCategory.SEION, KanaRow.SA, "sa", 2),
        KanaCharacter(14, "せ", "セ", "세", "se", KanaCategory.SEION, KanaRow.SA, "sa", 3),
        KanaCharacter(15, "そ", "ソ", "소", "so", KanaCategory.SEION, KanaRow.SA, "sa", 4),

        // た행
        KanaCharacter(16, "た", "タ", "타", "ta", KanaCategory.SEION, KanaRow.TA, "ta", 0),
        KanaCharacter(17, "ち", "チ", "치", "chi", KanaCategory.SEION, KanaRow.TA, "ta", 1),
        KanaCharacter(18, "つ", "ツ", "츠", "tsu", KanaCategory.SEION, KanaRow.TA, "ta", 2),
        KanaCharacter(19, "て", "テ", "테", "te", KanaCategory.SEION, KanaRow.TA, "ta", 3),
        KanaCharacter(20, "と", "ト", "토", "to", KanaCategory.SEION, KanaRow.TA, "ta", 4),

        // な행
        KanaCharacter(21, "な", "ナ", "나", "na", KanaCategory.SEION, KanaRow.NA, "na", 0),
        KanaCharacter(22, "に", "ニ", "니", "ni", KanaCategory.SEION, KanaRow.NA, "na", 1),
        KanaCharacter(23, "ぬ", "ヌ", "누", "nu", KanaCategory.SEION, KanaRow.NA, "na", 2),
        KanaCharacter(24, "ね", "ネ", "네", "ne", KanaCategory.SEION, KanaRow.NA, "na", 3),
        KanaCharacter(25, "の", "ノ", "노", "no", KanaCategory.SEION, KanaRow.NA, "na", 4),

        // は행
        KanaCharacter(26, "は", "ハ", "하", "ha", KanaCategory.SEION, KanaRow.HA, "ha", 0),
        KanaCharacter(27, "ひ", "ヒ", "히", "hi", KanaCategory.SEION, KanaRow.HA, "ha", 1),
        KanaCharacter(28, "ふ", "フ", "후", "fu", KanaCategory.SEION, KanaRow.HA, "ha", 2),
        KanaCharacter(29, "へ", "ヘ", "헤", "he", KanaCategory.SEION, KanaRow.HA, "ha", 3),
        KanaCharacter(30, "ほ", "ホ", "호", "ho", KanaCategory.SEION, KanaRow.HA, "ha", 4),

        // ま행
        KanaCharacter(31, "ま", "マ", "마", "ma", KanaCategory.SEION, KanaRow.MA, "ma", 0),
        KanaCharacter(32, "み", "ミ", "미", "mi", KanaCategory.SEION, KanaRow.MA, "ma", 1),
        KanaCharacter(33, "む", "ム", "무", "mu", KanaCategory.SEION, KanaRow.MA, "ma", 2),
        KanaCharacter(34, "め", "メ", "메", "me", KanaCategory.SEION, KanaRow.MA, "ma", 3),
        KanaCharacter(35, "も", "モ", "모", "mo", KanaCategory.SEION, KanaRow.MA, "ma", 4),

        // や행
        KanaCharacter(36, "や", "ヤ", "야", "ya", KanaCategory.SEION, KanaRow.YA, "ya", 0),
        KanaCharacter(37, "ゆ", "ユ", "유", "yu", KanaCategory.SEION, KanaRow.YA, "ya", 2),
        KanaCharacter(38, "よ", "ヨ", "요", "yo", KanaCategory.SEION, KanaRow.YA, "ya", 4),

        // ら행
        KanaCharacter(39, "ら", "ラ", "라", "ra", KanaCategory.SEION, KanaRow.RA, "ra", 0),
        KanaCharacter(40, "り", "リ", "리", "ri", KanaCategory.SEION, KanaRow.RA, "ra", 1),
        KanaCharacter(41, "る", "ル", "루", "ru", KanaCategory.SEION, KanaRow.RA, "ra", 2),
        KanaCharacter(42, "れ", "レ", "레", "re", KanaCategory.SEION, KanaRow.RA, "ra", 3),
        KanaCharacter(43, "ろ", "ロ", "로", "ro", KanaCategory.SEION, KanaRow.RA, "ra", 4),

        // わ행 + ん
        KanaCharacter(44, "わ", "ワ", "와", "wa", KanaCategory.SEION, KanaRow.WA, "wa", 0),
        KanaCharacter(
            id = 45,
            hiragana = "を",
            katakana = "ヲ",
            koreanReading = "오",
            romaji = "o",
            category = KanaCategory.SEION,
            row = KanaRow.WA,
            chartRowKey = "wa",
            columnIndex = 4,
            disambiguationHintKo = "조사 '오' (입력: wo)",
            disambiguationHintEn = "Particle 'o' (type: wo)"
        ),
        KanaCharacter(46, "ん", "ン", "응", "n", KanaCategory.SEION, KanaRow.WA, "n", 0),

        // ===== 탁음 · 반탁음 (Dakuon & Handakuon: 25자) =====
        // が행
        KanaCharacter(47, "が", "ガ", "가", "ga", KanaCategory.DAKUON_HANDAKUON, KanaRow.KA, "ga", 0),
        KanaCharacter(48, "ぎ", "ギ", "기", "gi", KanaCategory.DAKUON_HANDAKUON, KanaRow.KA, "ga", 1),
        KanaCharacter(49, "ぐ", "グ", "구", "gu", KanaCategory.DAKUON_HANDAKUON, KanaRow.KA, "ga", 2),
        KanaCharacter(50, "げ", "ゲ", "게", "ge", KanaCategory.DAKUON_HANDAKUON, KanaRow.KA, "ga", 3),
        KanaCharacter(51, "ご", "ゴ", "고", "go", KanaCategory.DAKUON_HANDAKUON, KanaRow.KA, "ga", 4),

        // ざ행
        KanaCharacter(52, "ざ", "ザ", "자", "za", KanaCategory.DAKUON_HANDAKUON, KanaRow.SA, "za", 0),
        KanaCharacter(
            id = 53,
            hiragana = "じ",
            katakana = "ジ",
            koreanReading = "지",
            romaji = "ji",
            category = KanaCategory.DAKUON_HANDAKUON,
            row = KanaRow.SA,
            chartRowKey = "za",
            columnIndex = 1,
            disambiguationHintKo = "さ행 탁음 (し의 탁음)",
            disambiguationHintEn = "Voiced shi (sa-row)"
        ),
        KanaCharacter(
            id = 54,
            hiragana = "ず",
            katakana = "ズ",
            koreanReading = "즈",
            romaji = "zu",
            category = KanaCategory.DAKUON_HANDAKUON,
            row = KanaRow.SA,
            chartRowKey = "za",
            columnIndex = 2,
            disambiguationHintKo = "さ행 탁음 (す의 탁음)",
            disambiguationHintEn = "Voiced su (sa-row)"
        ),
        KanaCharacter(55, "ぜ", "ゼ", "제", "ze", KanaCategory.DAKUON_HANDAKUON, KanaRow.SA, "za", 3),
        KanaCharacter(56, "ぞ", "ゾ", "조", "zo", KanaCategory.DAKUON_HANDAKUON, KanaRow.SA, "za", 4),

        // だ행
        KanaCharacter(57, "だ", "ダ", "다", "da", KanaCategory.DAKUON_HANDAKUON, KanaRow.TA, "da", 0),
        KanaCharacter(
            id = 58,
            hiragana = "ぢ",
            katakana = "ヂ",
            koreanReading = "지",
            romaji = "ji",
            category = KanaCategory.DAKUON_HANDAKUON,
            row = KanaRow.TA,
            chartRowKey = "da",
            columnIndex = 1,
            disambiguationHintKo = "た행 탁음 (입력: di)",
            disambiguationHintEn = "Voiced chi (type: di)"
        ),
        KanaCharacter(
            id = 59,
            hiragana = "づ",
            katakana = "ヅ",
            koreanReading = "즈",
            romaji = "zu",
            category = KanaCategory.DAKUON_HANDAKUON,
            row = KanaRow.TA,
            chartRowKey = "da",
            columnIndex = 2,
            disambiguationHintKo = "た행 탁음 (입력: du)",
            disambiguationHintEn = "Voiced tsu (type: du)"
        ),
        KanaCharacter(60, "で", "デ", "데", "de", KanaCategory.DAKUON_HANDAKUON, KanaRow.TA, "da", 3),
        KanaCharacter(61, "ど", "ド", "도", "do", KanaCategory.DAKUON_HANDAKUON, KanaRow.TA, "da", 4),

        // ば행
        KanaCharacter(62, "ば", "バ", "바", "ba", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "ba", 0),
        KanaCharacter(63, "び", "ビ", "비", "bi", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "ba", 1),
        KanaCharacter(64, "ぶ", "ブ", "부", "bu", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "ba", 2),
        KanaCharacter(65, "べ", "ベ", "베", "be", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "ba", 3),
        KanaCharacter(66, "ぼ", "ボ", "보", "bo", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "ba", 4),

        // ぱ행 (반탁음)
        KanaCharacter(67, "ぱ", "パ", "파", "pa", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "pa", 0),
        KanaCharacter(68, "ぴ", "ピ", "피", "pi", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "pa", 1),
        KanaCharacter(69, "ぷ", "プ", "푸", "pu", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "pa", 2),
        KanaCharacter(70, "ぺ", "ペ", "페", "pe", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "pa", 3),
        KanaCharacter(71, "ぽ", "ポ", "포", "po", KanaCategory.DAKUON_HANDAKUON, KanaRow.HA, "pa", 4),

        // ===== 요음 (Yoon: 33자) =====
        // きゃ행
        KanaCharacter(72, "きゃ", "キャ", "캬", "kya", KanaCategory.YOON, KanaRow.KA, "kya", 0),
        KanaCharacter(73, "きゅ", "キュ", "큐", "kyu", KanaCategory.YOON, KanaRow.KA, "kya", 1),
        KanaCharacter(74, "きょ", "キョ", "쿄", "kyo", KanaCategory.YOON, KanaRow.KA, "kya", 2),

        // しゃ행
        KanaCharacter(75, "しゃ", "シャ", "샤", "sha", KanaCategory.YOON, KanaRow.SA, "sha", 0),
        KanaCharacter(76, "しゅ", "シュ", "슈", "shu", KanaCategory.YOON, KanaRow.SA, "sha", 1),
        KanaCharacter(77, "しょ", "ショ", "쇼", "sho", KanaCategory.YOON, KanaRow.SA, "sha", 2),

        // ちゃ행
        KanaCharacter(78, "ちゃ", "チャ", "챠", "cha", KanaCategory.YOON, KanaRow.TA, "cha", 0),
        KanaCharacter(79, "ちゅ", "チュ", "츄", "chu", KanaCategory.YOON, KanaRow.TA, "cha", 1),
        KanaCharacter(80, "ちょ", "チョ", "쵸", "cho", KanaCategory.YOON, KanaRow.TA, "cha", 2),

        // にゃ행
        KanaCharacter(81, "にゃ", "ニャ", "냐", "nya", KanaCategory.YOON, KanaRow.NA, "nya", 0),
        KanaCharacter(82, "にゅ", "ニュ", "뉴", "nyu", KanaCategory.YOON, KanaRow.NA, "nya", 1),
        KanaCharacter(83, "にょ", "ニョ", "뇨", "nyo", KanaCategory.YOON, KanaRow.NA, "nya", 2),

        // ひゃ행
        KanaCharacter(84, "ひゃ", "ヒャ", "햐", "hya", KanaCategory.YOON, KanaRow.HA, "hya", 0),
        KanaCharacter(85, "ひゅ", "ヒュ", "휴", "hyu", KanaCategory.YOON, KanaRow.HA, "hya", 1),
        KanaCharacter(86, "ひょ", "ヒョ", "효", "hyo", KanaCategory.YOON, KanaRow.HA, "hya", 2),

        // みゃ행
        KanaCharacter(87, "みゃ", "ミャ", "먀", "mya", KanaCategory.YOON, KanaRow.MA, "mya", 0),
        KanaCharacter(88, "みゅ", "ミュ", "뮤", "myu", KanaCategory.YOON, KanaRow.MA, "mya", 1),
        KanaCharacter(89, "みょ", "ミョ", "묘", "myo", KanaCategory.YOON, KanaRow.MA, "mya", 2),

        // りゃ행
        KanaCharacter(90, "りゃ", "リャ", "랴", "rya", KanaCategory.YOON, KanaRow.RA, "rya", 0),
        KanaCharacter(91, "りゅ", "リュ", "류", "ryu", KanaCategory.YOON, KanaRow.RA, "rya", 1),
        KanaCharacter(92, "りょ", "リョ", "료", "ryo", KanaCategory.YOON, KanaRow.RA, "rya", 2),

        // ぎゃ행
        KanaCharacter(93, "ぎゃ", "ギャ", "갸", "gya", KanaCategory.YOON, KanaRow.KA, "gya", 0),
        KanaCharacter(94, "ぎゅ", "ギュ", "규", "gyu", KanaCategory.YOON, KanaRow.KA, "gya", 1),
        KanaCharacter(95, "ぎょ", "ギョ", "교", "gyo", KanaCategory.YOON, KanaRow.KA, "gya", 2),

        // じゃ행
        KanaCharacter(96, "じゃ", "ジャ", "쟈", "ja", KanaCategory.YOON, KanaRow.SA, "ja", 0),
        KanaCharacter(97, "じゅ", "ジュ", "쥬", "ju", KanaCategory.YOON, KanaRow.SA, "ja", 1),
        KanaCharacter(98, "じょ", "ジョ", "죠", "jo", KanaCategory.YOON, KanaRow.SA, "ja", 2),

        // びゃ행
        KanaCharacter(99, "びゃ", "ビャ", "뱌", "bya", KanaCategory.YOON, KanaRow.HA, "bya", 0),
        KanaCharacter(100, "びゅ", "ビュ", "뷰", "byu", KanaCategory.YOON, KanaRow.HA, "bya", 1),
        KanaCharacter(101, "びょ", "ビョ", "뵤", "byo", KanaCategory.YOON, KanaRow.HA, "bya", 2),

        // ぴゃ행
        KanaCharacter(102, "ぴゃ", "ピャ", "퍄", "pya", KanaCategory.YOON, KanaRow.HA, "pya", 0),
        KanaCharacter(103, "ぴゅ", "ピュ", "퓨", "pyu", KanaCategory.YOON, KanaRow.HA, "pya", 1),
        KanaCharacter(104, "ぴょ", "ピョ", "표", "pyo", KanaCategory.YOON, KanaRow.HA, "pya", 2)
    )

    private val byIdMap: Map<Int, KanaCharacter> = allCharacters.associateBy { it.id }

    fun findById(id: Int): KanaCharacter? = byIdMap[id]

    val seionChartRowsOrder: List<String> = listOf("a", "ka", "sa", "ta", "na", "ha", "ma", "ya", "ra", "wa", "n")
    val dakuonChartRowsOrder: List<String> = listOf("ga", "za", "da", "ba", "pa")
    val yoonChartRowsOrder: List<String> = listOf("kya", "sha", "cha", "nya", "hya", "mya", "rya", "gya", "ja", "bya", "pya")
}

package com.darkkaiser.kanadeck.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.darkkaiser.kanadeck.R
import com.darkkaiser.kanadeck.data.model.KanaCategory
import com.darkkaiser.kanadeck.data.model.KanaRow

@Composable
fun isKoreanLocale(): Boolean {
    val locales = LocalConfiguration.current.locales
    val language = if (!locales.isEmpty) locales[0]?.language else null
    return language == "ko"
}

@Composable
fun KanaCategory.localizedName(): String = when (this) {
    KanaCategory.SEION -> stringResource(R.string.category_seion)
    KanaCategory.DAKUON_HANDAKUON -> stringResource(R.string.category_dakuon)
    KanaCategory.YOON -> stringResource(R.string.category_yoon)
}

@Composable
fun KanaRow.localizedChipLabel(): String {
    val suffix = stringResource(R.string.row_suffix)
    return if (isKoreanLocale()) {
        "$hiraganaLabel$suffix"
    } else {
        "$hiraganaLabel ($romajiLabel)"
    }
}

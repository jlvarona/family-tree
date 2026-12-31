package com.moxietech.family_tree.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.intl.Locale
import com.moxietech.family_tree.format.DateFormat
import com.moxietech.family_tree.format.DateFormats
import com.moxietech.family_tree.format.DateDisplay
import com.moxietech.family_tree.format.DateLabels
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.date_after
import family_tree.app.shared.generated.resources.date_about
import family_tree.app.shared.generated.resources.date_bc
import family_tree.app.shared.generated.resources.date_before
import family_tree.app.shared.generated.resources.date_between
import family_tree.app.shared.generated.resources.date_month_1
import family_tree.app.shared.generated.resources.date_month_10
import family_tree.app.shared.generated.resources.date_month_11
import family_tree.app.shared.generated.resources.date_month_12
import family_tree.app.shared.generated.resources.date_month_2
import family_tree.app.shared.generated.resources.date_month_3
import family_tree.app.shared.generated.resources.date_month_4
import family_tree.app.shared.generated.resources.date_month_5
import family_tree.app.shared.generated.resources.date_month_6
import family_tree.app.shared.generated.resources.date_month_7
import family_tree.app.shared.generated.resources.date_month_8
import family_tree.app.shared.generated.resources.date_month_9
import family_tree.app.shared.generated.resources.date_period
import family_tree.app.shared.generated.resources.date_period_from
import family_tree.app.shared.generated.resources.date_period_to
import family_tree.app.shared.generated.resources.date_period_words
import org.jetbrains.compose.resources.stringResource

/** FT-140: the words dates are shown with, in the app's language. */
@Composable
internal fun dateLabels(): DateLabels = DateLabels(
    months = listOf(
        stringResource(Res.string.date_month_1), stringResource(Res.string.date_month_2), stringResource(Res.string.date_month_3),
        stringResource(Res.string.date_month_4), stringResource(Res.string.date_month_5), stringResource(Res.string.date_month_6),
        stringResource(Res.string.date_month_7), stringResource(Res.string.date_month_8), stringResource(Res.string.date_month_9),
        stringResource(Res.string.date_month_10), stringResource(Res.string.date_month_11), stringResource(Res.string.date_month_12),
    ),
    about = stringResource(Res.string.date_about),
    before = stringResource(Res.string.date_before),
    after = stringResource(Res.string.date_after),
    between = stringResource(Res.string.date_between),
    period = stringResource(Res.string.date_period),
    periodFrom = stringResource(Res.string.date_period_from),
    periodTo = stringResource(Res.string.date_period_to),
    bc = stringResource(Res.string.date_bc),
    periodWords = stringResource(Res.string.date_period_words),
)

/**
 * FT-141: the format dates are written in for the signed-in person: their account's choice,
 * or for Automatic their platform locale's (provided by [FamilyTreeApp]). Never `AUTO`.
 */
internal val LocalDateFormat = staticCompositionLocalOf { DateFormat.MONTH_NAME }

/** FT-158: false while a new [LocalDateFormat] is still being saved, as a failed save takes it back. */
internal val LocalDateFormatSaved = staticCompositionLocalOf { true }

/** FT-141: [preference] (a `DateFormat` name from the account) resolved against the platform's locale. */
@Composable
internal fun effectiveDateFormat(preference: String?): DateFormat {
    val locale = Locale.current
    val chosen = DateFormats.of(preference) ?: DateFormat.AUTO
    // PR #53 review: Automatic follows the platform's own pattern for the full locale when it has one.
    val platform = if (chosen == DateFormat.AUTO) remember(locale) { platformDateOrder(locale.toLanguageTag()) } else null
    return DateFormats.effective(chosen, locale.language, locale.region, platform)
}

/** FT-140: a stored date as people read it (never the stored ISO text), or null for none; FT-141: in the person's format. */
@Composable
internal fun shownDate(value: String?): String? {
    val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return DateDisplay.format(text, dateLabels(), LocalDateFormat.current)
}

/** FT-133: [shownDate] shortened to years where that stays true (`DateDisplay.formatYears`), for narrow places. */
@Composable
internal fun shownYears(value: String?): String? {
    val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return DateDisplay.formatYears(text, dateLabels(), LocalDateFormat.current)
}

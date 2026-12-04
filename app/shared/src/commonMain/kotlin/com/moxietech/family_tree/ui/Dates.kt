package com.moxietech.family_tree.ui

import androidx.compose.runtime.Composable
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
)

/** FT-140: a stored date as people read it (never the stored ISO text), or null for none. */
@Composable
internal fun shownDate(value: String?): String? {
    val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return DateDisplay.format(text, dateLabels())
}

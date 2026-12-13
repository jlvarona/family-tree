package com.moxietech.family_tree.ui

import androidx.compose.runtime.Composable
import com.moxietech.family_tree.relationships.ChildLink
import family_tree.app.shared.generated.resources.Res
import family_tree.app.shared.generated.resources.relation_not_specified
import family_tree.app.shared.generated.resources.summary_parent_relation
import org.jetbrains.compose.resources.stringResource

/**
 * FT-142: a child's relationship to the parents of a family, always written out: one word
 * when every parent has the same relationship recorded ("Biological"), otherwise one entry per
 * parent in partner order ("Ana: Biological, Luis: Step"), with "Not specified" where nothing
 * is recorded to that parent.
 */
@Composable
internal fun parentRelationsLabel(parents: List<String>, link: ChildLink, name: (String?) -> String): String {
    val shared = link.sharedRelation
    if (shared != null && parents.all { link.relationTo(it) == shared }) return stringResource(relationName(shared))
    if (parents.size == 1) return relationOrNotSpecified(link, parents.single())
    return parents.map { parent -> stringResource(Res.string.summary_parent_relation, name(parent), relationOrNotSpecified(link, parent)) }
        .joinToString(", ")
}

@Composable
private fun relationOrNotSpecified(link: ChildLink, parent: String): String =
    stringResource(link.relationTo(parent)?.let(::relationName) ?: Res.string.relation_not_specified)

package com.moxietech.family_tree.cache

import com.moxietech.family_tree.api.AccountDto
import com.moxietech.family_tree.api.CitationDto
import com.moxietech.family_tree.api.EventDto
import com.moxietech.family_tree.api.PersonDto
import com.moxietech.family_tree.api.SourceDto
import com.moxietech.family_tree.api.TreeCapabilitiesDto
import com.moxietech.family_tree.api.TreeDto
import com.moxietech.family_tree.api.TreeGraphDto
import com.moxietech.family_tree.client.FamilyTreeApi
import com.moxietech.family_tree.client.apiType
import com.moxietech.family_tree.client.targetId
import com.moxietech.family_tree.domain.CitationTarget
import kotlinx.serialization.builtins.ListSerializer

/**
 * FT-022: [FamilyTreeApi] with the reads the app shows kept in [cache] for offline use (network
 * first, the saved answer when the server can't be reached). Writes, proposals, activity,
 * invitations and media links go straight to [api], so nothing is changed while offline. A saved
 * date format (FT-158) updates the account's copy, so it still applies when next offline.
 */
class CachingFamilyTreeApi(private val api: FamilyTreeApi, private val cache: OfflineCache) : FamilyTreeApi by api {
    override suspend fun me(): AccountDto = cache.read("me", null, AccountDto.serializer()) { api.me() }

    override suspend fun updateDateFormat(dateFormat: String): AccountDto =
        cache.change("me", AccountDto.serializer(), onto = { newer, answer -> newer.copy(dateFormat = answer.dateFormat) }) { api.updateDateFormat(dateFormat) }

    override suspend fun trees(): List<TreeDto> = cache.read("trees", null, ListSerializer(TreeDto.serializer())) {
        // FT-149: only the server's list says which trees are gone; a saved one may be older than a tree joined since.
        val asked = cache.treeDeletions()
        api.trees().also { trees -> cache.keepOnlyTrees(trees.map { it.id }, asked) }
    }

    override suspend fun tree(treeId: String): TreeDto =
        cache.read("tree/$treeId", treeId, TreeDto.serializer(), treeRecord = true) { api.tree(treeId) }

    override suspend fun graph(treeId: String): TreeGraphDto =
        // FT-112: "-v2" since child links carry each parent's relationship; a copy saved before
        // (family-level relations, no entries) is never read, so it can't show every child as "Not specified".
        cache.read("graph-v2/$treeId", treeId, TreeGraphDto.serializer(), treeRecord = true) { api.graph(treeId) }

    override suspend fun capabilities(treeId: String): TreeCapabilitiesDto =
        cache.read("capabilities/$treeId", treeId, TreeCapabilitiesDto.serializer(), treeRecord = true) { api.capabilities(treeId) }

    override suspend fun person(treeId: String, personId: String): PersonDto =
        cache.read("person/$treeId/$personId", treeId, PersonDto.serializer()) { api.person(treeId, personId) }

    override suspend fun ancestors(treeId: String, personId: String): List<PersonDto> =
        cache.read("ancestors/$treeId/$personId", treeId, people) { api.ancestors(treeId, personId) }

    override suspend fun descendants(treeId: String, personId: String): List<PersonDto> =
        cache.read("descendants/$treeId/$personId", treeId, people) { api.descendants(treeId, personId) }

    override suspend fun side(treeId: String, personId: String, depth: Int?, includePartners: Boolean): List<PersonDto> =
        cache.read("side/$treeId/$personId?depth=${depth ?: "all"}&partners=$includePartners", treeId, people) {
            api.side(treeId, personId, depth, includePartners)
        }

    override suspend fun events(treeId: String, personId: String): List<EventDto> =
        cache.read("events/$treeId/$personId", treeId, ListSerializer(EventDto.serializer())) { api.events(treeId, personId) }

    override suspend fun sources(treeId: String): List<SourceDto> =
        cache.read("sources/$treeId", treeId, ListSerializer(SourceDto.serializer())) { api.sources(treeId) }

    override suspend fun citations(treeId: String, target: CitationTarget): List<CitationDto> =
        cache.read("citations/$treeId/${target.apiType}/${target.targetId}", treeId, ListSerializer(CitationDto.serializer())) {
            api.citations(treeId, target)
        }

    private companion object {
        val people = ListSerializer(PersonDto.serializer())
    }
}

package db.migration

import com.moxietech.family_tree.format.DateText
import com.moxietech.family_tree.format.IsoDates
import com.moxietech.family_tree.server.db.GedcomDateColumnType
import kotlinx.datetime.toJavaLocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context
import java.sql.Connection
import java.sql.Types

/**
 * FT-140: dates become ISO 8601 / EDTF (decisions table, "Dates: storage, validation and
 * format"). A Kotlin migration, as the conversion is the `:core` one ([DateText]) the server
 * and clients share; SQL couldn't apply the same rules.
 *
 * - Union start and end dates, event dates and source dates: a text the old written forms
 *   read ("12 Mar 1901", "abt 1890", "bet 1880 and 1885", …) becomes its ISO form with its
 *   bounds recomputed; one that can't be read is cleared with its bounds (user decision,
 *   2026-12-04: existing data is test data and may be discarded; production starts empty).
 *   Versions are kept: the meaning of a converted date didn't change.
 * - Pending change proposals: the date keys of their stored request bodies are converted
 *   the same way; an unreadable one is left as it is, never changed silently, and approving
 *   that proposal is refused with `PROPOSAL_DATE_UNREADABLE`.
 * - Audit snapshots are never touched: revert reads them through [DateText].
 */
@Suppress("ClassName")
class V14__IsoDates : BaseJavaMigration() {

    private val columns = listOf(
        Triple("union_record", "start_date_text", "start_date"),
        Triple("union_record", "end_date_text", "end_date"),
        Triple("event", "date_text", "date"),
        Triple("source", "date_text", "date"),
    )

    override fun migrate(context: Context) {
        val connection = context.connection
        columns.forEach { (table, textColumn, prefix) -> convertColumn(connection, table, textColumn, prefix) }
        convertPendingProposals(connection)
    }

    private fun convertColumn(connection: Connection, table: String, textColumn: String, prefix: String) {
        val rows = buildList {
            connection.prepareStatement("select id, $textColumn from $table where $textColumn is not null").use { select ->
                select.executeQuery().use { rs -> while (rs.next()) add(rs.getObject(1) to rs.getString(2)) }
            }
        }
        val dateType = GedcomDateColumnType()
        connection.prepareStatement(
            "update $table set $textColumn = ?, ${prefix}_earliest = ?, ${prefix}_latest = ? where id = ?",
        ).use { update ->
            rows.forEach { (id, text) ->
                val date = DateText.toIso(text)?.let(IsoDates::toGedcomDate)
                if (date == null) {
                    update.setNull(1, Types.VARCHAR)
                    update.setNull(2, Types.DATE)
                    update.setNull(3, Types.DATE)
                } else {
                    update.setString(1, date.value)
                    date.earliest?.let { update.setObject(2, dateType.notNullValueToDB(it.toJavaLocalDate())) } ?: update.setNull(2, Types.DATE)
                    date.latest?.let { update.setObject(3, dateType.notNullValueToDB(it.toJavaLocalDate())) } ?: update.setNull(3, Types.DATE)
                }
                update.setObject(4, id)
                update.addBatch()
            }
            update.executeBatch()
        }
    }

    private fun convertPendingProposals(connection: Connection) {
        val json = Json { encodeDefaults = true; explicitNulls = true }
        val rows = buildList {
            connection.prepareStatement("select id, payload from change_proposal where status = 'PENDING'").use { select ->
                select.executeQuery().use { rs -> while (rs.next()) add(rs.getObject(1) to rs.getString(2)) }
            }
        }
        connection.prepareStatement("update change_proposal set payload = ? where id = ?").use { update ->
            rows.forEach { (id, payload) ->
                val body = runCatching { json.parseToJsonElement(payload) as JsonObject }.getOrNull() ?: return@forEach
                var changed = false
                val converted = JsonObject(
                    body.mapValues { (key, value) ->
                        val text = (value as? JsonPrimitive)?.takeIf { key in DATE_KEYS && it.isString }?.contentOrNull
                        val iso = text?.let(DateText::toIso)
                        if (iso != null && iso != text) {
                            changed = true
                            JsonPrimitive(iso)
                        } else {
                            value
                        }
                    },
                )
                if (changed) {
                    update.setString(1, json.encodeToString(JsonObject.serializer(), converted))
                    update.setObject(2, id)
                    update.addBatch()
                }
            }
            update.executeBatch()
        }
    }

    private companion object {
        val DATE_KEYS = setOf("startDate", "endDate", "date")
    }
}

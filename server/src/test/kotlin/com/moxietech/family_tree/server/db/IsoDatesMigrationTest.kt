package com.moxietech.family_tree.server.db

import org.flywaydb.core.Flyway
import org.junit.ClassRule
import org.junit.Test
import org.postgresql.ds.PGSimpleDataSource
import org.testcontainers.containers.PostgreSQLContainer
import java.sql.Connection
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FT-140: V14 turns stored dates into ISO 8601 / EDTF with their bounds recomputed, keeping
 * versions; a date the old forms can't read is cleared (test data, user decision). Pending
 * proposals' dates are converted, an unreadable one left unchanged; decided proposals and
 * audit snapshots are never touched.
 */
class IsoDatesMigrationTest {

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `V14 converts stored and proposed dates to ISO and leaves history alone`() {
        val db = freshDatabase()
        migrate(db, target = "13")
        db.connection.use { c ->
            val account = c.string("insert into account (email, display_name) values ('v14@example.com', 'Owner') returning id")!!
            val tree = c.string("insert into tree (name, owner_account_id) values ('Family', '$account') returning id")!!
            c.string("insert into membership (tree_id, account_id, status) values ('$tree', '$account', 'ACTIVE') returning tree_id")
            fun person(name: String) = c.string(
                "insert into person (tree_id, given_names, surname_paternal, sex, is_living) values ('$tree', '$name', 'Ruiz', 'UNKNOWN', false) returning id",
            )!!
            val a = person("Ana")
            val b = person("Luis")
            fun text(value: String?) = value?.let { "'$it'" } ?: "null"
            val union = c.string(
                """
                insert into union_record (tree_id, partner1_id, partner2_id, type, start_date_text, end_date_text, version)
                values ('$tree', '$a', '$b', 'MARRIED', 'abt 1890', '12 Mar 1901', 4) returning id
                """.trimIndent(),
            )!!
            fun event(date: String?) = c.string(
                "insert into event (tree_id, person_id, type, date_text, version) values ('$tree', '$a', 'RESIDENCE', ${text(date)}, 2) returning id",
            )!!
            val between = event("bet 1880 and 1885")
            val before = event("bef 12 ene 1901")
            val unreadable = event("sometime in spring")
            // PR #52 review: a readable range written at mixed precision keeps its window.
            val mixed = event("bet Mar 1901 and 1901")
            val none = event(null)
            val source = c.string("insert into source (tree_id, title, type, date_text) values ('$tree', 'Census', 'CENSUS', 'Mar 1901') returning id")!!

            fun proposal(status: String, payload: String) = c.string(
                """
                insert into change_proposal (id, tree_id, proposer_account_id, operation, payload, subject_ids, reason, status,
                                             reviewer_account_id, approved_fields, decided_at)
                values (gen_random_uuid(), '$tree', '$account', 'CREATE_UNION', '$payload', array['$a'::uuid], 'OUTSIDE_BRANCH', '$status',
                        ${if (status == "APPLIED") "'$account'" else "null"}, ${if (status == "APPLIED") "'[]'" else "null"},
                        ${if (status == "PENDING") "null" else "now()"})
                returning id
                """.trimIndent(),
            )!!
            val pending = proposal("PENDING", """{"partner1Id":"$a","partner2Id":"$b","type":"MARRIED","startDate":"abt 1890","endDate":null,"endReason":null}""")
            val pendingUnreadable = proposal("PENDING", """{"partner1Id":"$a","partner2Id":"$b","type":"MARRIED","startDate":"sometime","endDate":null,"endReason":null}""")
            val applied = proposal("APPLIED", """{"partner1Id":"$a","partner2Id":"$b","type":"MARRIED","startDate":"abt 1890","endDate":null,"endReason":null}""")
            val snapshot = """{"startDate":{"displayText":"abt 1890","earliestIso":"1888-01-01","latestIso":"1892-12-31"}}"""
            val audit = c.string(
                "insert into audit_log (tree_id, actor_account_id, entity_type, entity_id, action, before_json) values ('$tree', '$account', 'Union', '$union', 'UPDATE', '$snapshot') returning id",
            )!!

            migrate(db, target = "14")

            assertEquals(
                "1890~|1888-01-01|1892-12-31|1901-03-12|1901-03-12|1901-03-12|4",
                c.string("select concat_ws('|', start_date_text, start_date_earliest, start_date_latest, end_date_text, end_date_earliest, end_date_latest, version) from union_record where id = '$union'"),
            )
            fun eventRow(id: String) = c.string("select concat_ws('|', coalesce(date_text, '-'), coalesce(date_earliest::text, '-'), coalesce(date_latest::text, '-'), version) from event where id = '$id'")
            assertEquals("[1880..1885]|1880-01-01|1885-12-31|2", eventRow(between))
            assertEquals("[..1901-01-12]|-|1901-01-12|2", eventRow(before))
            assertEquals("-|-|-|2", eventRow(unreadable), "cleared: existing data is test data")
            assertEquals("[1901-03..1901-12]|1901-03-01|1901-12-31|2", eventRow(mixed), "kept, as a conforming range")
            assertEquals("-|-|-|2", eventRow(none))
            assertEquals("1901-03|1901-03-01|1901-03-31", c.string("select concat_ws('|', date_text, date_earliest, date_latest) from source where id = '$source'"))

            fun payload(id: String) = c.string("select payload from change_proposal where id = '$id'")!!
            assertTrue("\"startDate\":\"1890~\"" in payload(pending), payload(pending))
            assertTrue("\"partner1Id\":\"$a\"" in payload(pending), "other keys kept: ${payload(pending)}")
            assertTrue("\"startDate\":\"sometime\"" in payload(pendingUnreadable), "unreadable left as it was: ${payload(pendingUnreadable)}")
            assertTrue("\"startDate\":\"abt 1890\"" in payload(applied), "decided proposals untouched: ${payload(applied)}")
            assertEquals(snapshot, c.string("select before_json from audit_log where id = '$audit'"), "audit is immutable")
        }
    }

    private fun freshDatabase(): DataSource {
        postgres.createConnection("").use { it.createStatement().execute("create database v14_migration_test") }
        return PGSimpleDataSource().apply {
            setURL(postgres.jdbcUrl.replaceAfterLast('/', "v14_migration_test"))
            user = postgres.username
            password = postgres.password
        }
    }

    private fun migrate(dataSource: DataSource, target: String) {
        Flyway.configure().dataSource(dataSource).target(target).load().migrate()
    }

    private fun Connection.string(sql: String): String? =
        createStatement().use { st -> st.executeQuery(sql).use { rs -> if (rs.next()) rs.getString(1) else null } }
}

package com.moxietech.family_tree.server.db

import org.flywaydb.core.Flyway
import org.junit.ClassRule
import org.junit.Test
import org.postgresql.ds.PGSimpleDataSource
import org.postgresql.util.PSQLException
import org.testcontainers.containers.PostgreSQLContainer
import java.sql.Connection
import javax.sql.DataSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/**
 * FT-113: V13 turns each former DIVORCED union into a marriage that ended in divorce,
 * keeping its end date exactly as stored (none or one) and its version; the other types
 * map one to one with no end reason. Afterwards DIVORCED and unknown end reasons are
 * refused, and write_request exists for request IDs.
 */
class UnionEndReasonMigrationTest {

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `V13 migrates legacy union types and adds request IDs`() {
        val db = freshDatabase()
        migrate(db, target = "12")
        db.connection.use { c ->
            val account = c.string("insert into account (email, display_name) values ('v13@example.com', 'Owner') returning id")!!
            val tree = c.string("insert into tree (name, owner_account_id) values ('Family', '$account') returning id")!!
            fun person(name: String) = c.string(
                "insert into person (tree_id, given_names, surname_paternal, sex, is_living) values ('$tree', '$name', 'Ruiz', 'UNKNOWN', false) returning id",
            )!!
            val a = person("Ana")
            val b = person("Luis")
            val r = person("Rosa")
            fun union(p1: String, p2: String, type: String, end: String?, version: Int) = c.string(
                """
                insert into union_record (tree_id, partner1_id, partner2_id, type, end_date_text, version)
                values ('$tree', '$p1', '$p2', '$type', ${end?.let { "'$it'" } ?: "null"}, $version) returning id
                """.trimIndent(),
            )!!
            val divorcedWithDate = union(a, b, "DIVORCED", "2012", 3)
            val divorcedNoDate = union(b, r, "DIVORCED", null, 1)
            val married = union(a, r, "MARRIED", null, 2)
            val partners = union(b, a, "PARTNERS", "2020", 1)
            val unknown = union(r, a, "UNKNOWN", null, 1)

            migrate(db, target = "13")

            fun row(id: String) = c.string("select type || '|' || coalesce(end_reason, '-') || '|' || coalesce(end_date_text, '-') || '|' || version from union_record where id = '$id'")
            assertEquals("MARRIED|DIVORCE|2012|3", row(divorcedWithDate))
            assertEquals("MARRIED|DIVORCE|-|1", row(divorcedNoDate))
            assertEquals("MARRIED|-|-|2", row(married))
            assertEquals("PARTNERS|-|2020|1", row(partners))
            assertEquals("UNKNOWN|-|-|1", row(unknown))
            assertNull(c.string("select id from union_record where type = 'DIVORCED'"))

            assertFailsWith<PSQLException> { union(a, b, "DIVORCED", null, 1) }
            assertFailsWith<PSQLException> { c.string("update union_record set end_reason = 'WIDOWED' where id = '$married' returning id") }
            assertEquals("SEPARATION", c.string("update union_record set end_reason = 'SEPARATION' where id = '$married' returning end_reason"))
            assertEquals("0", c.string("select count(*) from write_request"))
        }
    }

    private fun freshDatabase(): DataSource {
        postgres.createConnection("").use { it.createStatement().execute("create database v13_migration_test") }
        return PGSimpleDataSource().apply {
            setURL(postgres.jdbcUrl.replaceAfterLast('/', "v13_migration_test"))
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

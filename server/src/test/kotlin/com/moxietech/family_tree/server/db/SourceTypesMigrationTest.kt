package com.moxietech.family_tree.server.db

import com.moxietech.family_tree.domain.SourceType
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

/**
 * FT-062: V12 allows the four added source types. Sources written before it keep their
 * type, every `SourceType` is accepted afterwards, and anything else is still refused.
 */
class SourceTypesMigrationTest {

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `V12 keeps existing sources and accepts exactly the SourceType names`() {
        val db = freshDatabase()
        migrate(db, target = "11")
        db.connection.use { c ->
            val account = c.string("insert into account (email, display_name) values ('v12@example.com', 'Owner') returning id")!!
            val tree = c.string("insert into tree (name, owner_account_id) values ('Family', '$account') returning id")!!
            fun insert(type: String) = c.string("insert into source (tree_id, title, type) values ('$tree', 'A source', '$type') returning type")
            val before = insert("CHURCH_RECORD")
            // Before V12 the new types are refused.
            assertFailsWith<PSQLException> { insert("NOTARIAL_RECORD") }

            migrate(db, target = "12")

            assertEquals(before, c.string("select type from source where tree_id = '$tree'"))
            for (type in SourceType.entries) assertEquals(type.name, insert(type.name), type.name)
            for (type in listOf("notarial_record", "WILL", "")) assertFailsWith<PSQLException>(type) { insert(type) }
        }
    }

    private fun freshDatabase(): DataSource {
        postgres.createConnection("").use { it.createStatement().execute("create database v12_migration_test") }
        return PGSimpleDataSource().apply {
            setURL(postgres.jdbcUrl.replaceAfterLast('/', "v12_migration_test"))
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

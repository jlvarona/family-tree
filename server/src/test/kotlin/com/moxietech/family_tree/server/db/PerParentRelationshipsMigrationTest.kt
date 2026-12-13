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
 * FT-112: V17 discards every family-level child link (user decision, 2026-12-12: test data),
 * with the proposals and retry records of child-link writes, advances the graph generation of
 * the trees that had links, keeps people, families and other proposals, and stores a child's
 * relationship to each parent in `union_child_parent`.
 */
class PerParentRelationshipsMigrationTest {

    companion object {
        @JvmField
        @ClassRule
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `V17 discards family-level child links and stores relationships per parent`() {
        val db = freshDatabase()
        migrate(db, target = "16")
        db.connection.use { c ->
            val account = c.string("insert into account (email, display_name) values ('v17@example.com', 'Owner') returning id")!!
            fun tree(name: String) = c.string("insert into tree (name, owner_account_id) values ('$name', '$account') returning id")!!
            val tree = tree("Family")
            val quiet = tree("No children")
            c.exec("insert into tree_graph_generation (tree_id, generation) values ('$tree', 4), ('$quiet', 2) on conflict (tree_id) do update set generation = excluded.generation")
            c.exec("insert into membership (tree_id, account_id, status) values ('$tree', '$account', 'ACTIVE')")
            fun person(t: String, name: String) = c.string(
                "insert into person (tree_id, given_names, sex, is_living) values ('$t', '$name', 'UNKNOWN', false) returning id",
            )!!
            val ana = person(tree, "Ana")
            val luis = person(tree, "Luis")
            val sofia = person(tree, "Sofia")
            val other = person(quiet, "Otro")
            val union = c.string("insert into union_record (tree_id, partner1_id, partner2_id, type) values ('$tree', '$ana', '$luis', 'MARRIED') returning id")!!
            c.exec("insert into union_child (tree_id, union_id, child_id, relation) values ('$tree', '$union', '$sofia', 'STEP')")
            fun proposal(operation: String) = c.exec(
                """
                insert into change_proposal (id, tree_id, proposer_account_id, operation, target_id, payload, subject_ids, reason)
                values (gen_random_uuid(), '$tree', '$account', '$operation', '$union', '{}', array['$ana'::uuid], 'OUTSIDE_BRANCH')
                """.trimIndent(),
            )
            listOf("ADD_CHILD", "UPDATE_CHILD", "DELETE_CHILD", "UPDATE_UNION").forEach(::proposal)
            for ((operation, request) in listOf("ADD_CHILD" to "1", "CREATE_UNION_WITH_CHILD" to "2", "CREATE_UNION" to "3")) {
                c.exec(
                    "insert into write_request (tree_id, account_id, request_id, operation, fingerprint) " +
                        "values ('$tree', '$account', '00000000-0000-0000-0000-00000000000$request', '$operation', 'f')",
                )
            }

            migrate(db, target = "17")

            assertEquals("0", c.string("select count(*) from union_child"))
            assertEquals("3", c.string("select count(*) from person where tree_id = '$tree'"), "people stay")
            assertEquals(union, c.string("select id from union_record where tree_id = '$tree'"), "families stay")
            assertEquals("UPDATE_UNION", c.string("select string_agg(operation, ',') from change_proposal"), "only child-link proposals go")
            assertEquals("CREATE_UNION", c.string("select string_agg(operation, ',') from write_request"))
            assertEquals("5", c.string("select generation from tree_graph_generation where tree_id = '$tree'"), "cached scopes are rebuilt")
            assertEquals("2", c.string("select generation from tree_graph_generation where tree_id = '$quiet'"))
            assertNull(c.string("select column_name from information_schema.columns where table_name = 'union_child' and column_name = 'relation'"))

            // The new shape: one row per recorded parent, a person of the same tree, going with its link.
            c.exec("insert into union_child (tree_id, union_id, child_id) values ('$tree', '$union', '$sofia')")
            c.exec("insert into union_child_parent (tree_id, union_id, child_id, parent_id, relation) values ('$tree', '$union', '$sofia', '$ana', 'BIRTH')")
            c.exec("insert into union_child_parent (tree_id, union_id, child_id, parent_id, relation) values ('$tree', '$union', '$sofia', '$luis', 'STEP')")
            assertFailsWith<PSQLException>("unknown relation") {
                c.exec("update union_child_parent set relation = 'BIOLOGICAL' where parent_id = '$ana'")
            }
            assertFailsWith<PSQLException>("parent from another tree") {
                c.exec("insert into union_child_parent (tree_id, union_id, child_id, parent_id, relation) values ('$tree', '$union', '$sofia', '$other', 'BIRTH')")
            }
            assertFailsWith<PSQLException>("the same parent twice") {
                c.exec("insert into union_child_parent (tree_id, union_id, child_id, parent_id, relation) values ('$tree', '$union', '$sofia', '$ana', 'STEP')")
            }
            c.exec("delete from union_child where child_id = '$sofia'")
            assertEquals("0", c.string("select count(*) from union_child_parent"), "the rows go with the link")
        }
    }

    private fun freshDatabase(): DataSource {
        postgres.createConnection("").use { it.createStatement().execute("create database v17_migration_test") }
        return PGSimpleDataSource().apply {
            setURL(postgres.jdbcUrl.replaceAfterLast('/', "v17_migration_test"))
            user = postgres.username
            password = postgres.password
        }
    }

    private fun migrate(dataSource: DataSource, target: String) {
        Flyway.configure().dataSource(dataSource).target(target).load().migrate()
    }

    private fun Connection.exec(sql: String) {
        createStatement().use { it.execute(sql) }
    }

    private fun Connection.string(sql: String): String? =
        createStatement().use { st -> st.executeQuery(sql).use { rs -> if (rs.next()) rs.getString(1) else null } }
}

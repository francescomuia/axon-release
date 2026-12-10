package com.fmuiapps.axon.release; // Adegua al package effettivo

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

@QuarkusTest
class MigrationTest {

    private static final String MARKER_ID = "catalog-001-baseline-marker";
    private static final String BASELINE_TAG = "v1.0.0-baseline";

    @Inject
    DataSource dataSource;

    @Test
    void baselineIsRegisteredInLiquibaseTables() throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            String schema = connection.getSchema();
            assertTrue(schema != null && !schema.isBlank(),
                    "Lo schema corrente del datasource deve essere definito");

            DatabaseMetaData metadata = connection.getMetaData();

            assertTableExists(metadata, connection.getCatalog(), schema, "databasechangelog");
            assertTableExists(metadata, connection.getCatalog(), schema, "databasechangeloglock");

            // Usa lo schema corrente anche nella query, quotandolo tramite JDBC.
            String quote = metadata.getIdentifierQuoteString().trim();
            assertFalse(quote.isEmpty(), "Il database deve supportare identificatori quotati");
            String quotedSchema = quote + schema.replace(quote, quote + quote) + quote;
            String sql = "SELECT exectype, tag FROM " + quotedSchema
                    + ".databasechangelog WHERE id = ? AND author = ?";

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, MARKER_ID);
                statement.setString(2, "fmuia");

                try (ResultSet rows = statement.executeQuery()) {
                    assertTrue(rows.next(), "Il marker della baseline deve essere presente");
                    assertEquals("EXECUTED", rows.getString("exectype"));
                    assertEquals(BASELINE_TAG, rows.getString("tag"));
                    assertFalse(rows.next(), "Il marker non deve comparire più di una volta");
                }
            }
        }
    }

    private static void assertTableExists(
            DatabaseMetaData metadata, String catalog, String schema, String table)
            throws SQLException {
        try (ResultSet tables = metadata.getTables(catalog, schema, table, new String[] {"TABLE"})) {
            assertTrue(tables.next(), "Tabella Liquibase mancante: " + schema + "." + table);
        }
    }
}

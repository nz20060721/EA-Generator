package io.eagenerator;

import com.healthmarketscience.jackcess.DatabaseBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static io.eagenerator.CliTest.*;
import static io.eagenerator.RepositoryTest.*;
import static org.junit.jupiter.api.Assertions.*;

final class MixedProjectTest {
    @TempDir Path temp;

    @ParameterizedTest
    @ValueSource(strings = {"eap", "qea", "qeax"})
    void writesMixedProjectsAndInspectsDiagramMembership(String extension) throws Exception {
        Path sqliteBase = temp.resolve("base.qea");
        seedSqlite(sqliteBase);
        Path template = sqliteBase;
        if ("eap".equals(extension)) {
            template = temp.resolve("base.eapx");
            seedJet(sqliteBase, template);
        }
        byte[] before = Files.readAllBytes(template);
        Path output = temp.resolve("library." + extension);
        call("generate", PROJECT.toString(), template.toString(), output.toString(), "--json").ok();
        byte[] written = Files.readAllBytes(output);
        var result = call("inspect", output.toString(), "--json").ok();
        assertEquals(3, result.at("/tables/t_diagram").asInt());
        assertEquals(3, result.at("/tables/t_package").asInt());
        assertEquals(9, result.at("/tables/t_diagramobjects").asInt());
        assertEquals(6, result.at("/tables/t_diagramlinks").asInt());
        assertEquals("Component", result.at("/diagrams/0/eaType").asText());
        assertEquals("Library services", result.at("/diagrams/0/name").asText());
        assertEquals("Logical", result.at("/diagrams/1/eaType").asText());
        assertEquals("Use Case", result.at("/diagrams/2/eaType").asText());
        assertEquals(result.at("/diagrams/0/packageId"), result.at("/diagrams/1/packageId"));
        assertNotEquals(result.at("/diagrams/1/packageId"), result.at("/diagrams/2/packageId"));
        assertArrayEquals(before, Files.readAllBytes(template));
        assertArrayEquals(written, Files.readAllBytes(output));

        if ("eap".equals(extension)) {
            verifyJet(output);
        } else {
            verifySqlite(output);
        }
        noTemporaryFiles();
    }

    @Test
    void writesAStandaloneComponentAndDoesNotRequireClassTables() throws Exception {
        Path base = temp.resolve("base.qea");
        seedSqlite(base);
        try (var db = sqlite(base); var statement = db.createStatement()) {
            for (String table : RepositoryBackend.CLASS_MEMBER_TABLES) statement.execute("DROP TABLE " + table);
        }
        Path component = temp.resolve("component.qea");
        call("generate", COMPONENT.toString(), base.toString(), component.toString(), "--json").ok();
        assertEquals("Component", call("inspect", component.toString(), "--json").ok().at("/diagrams/0/eaType").asText());

        byte[] before = Files.readAllBytes(base);
        Path project = temp.resolve("partial.qea");
        call("generate", PROJECT.toString(), base.toString(), project.toString(), "--json").error(4, "INVALID_TEMPLATE");
        assertFalse(Files.exists(project));
        assertArrayEquals(before, Files.readAllBytes(base));
        noTemporaryFiles();
    }

    private static void verifyJet(Path path) throws IOException {
        try (var db = new DatabaseBuilder(path).setReadOnly(true).open()) {
            assertEquals("cardNumber", db.getTable("t_attribute").iterator().next().getString("Name"));
            assertEquals("renew", db.getTable("t_operation").iterator().next().getString("Name"));
            assertEquals("days", db.getTable("t_operationparams").iterator().next().getString("Name"));
            boolean classAssociation = false;
            boolean realization = false;
            for (var row : db.getTable("t_connector")) {
                if ("borrows".equals(row.getString("Name"))) {
                    assertEquals("0..*", row.getString("DestCard"));
                    classAssociation = true;
                }
                if ("Realisation".equals(row.getString("Connector_Type"))) realization = true;
            }
            assertTrue(classAssociation);
            assertTrue(realization);
        }
    }

    private static void verifySqlite(Path path) throws Exception {
        try (var db = sqlite(path)) {
            assertEquals("2", scalar(db, """
                    SELECT count(*) FROM t_connector c
                    JOIN t_object a ON a.Object_ID = c.Start_Object_ID
                    JOIN t_object b ON b.Object_ID = c.End_Object_ID
                    WHERE c.Connector_Type IN ('Dependency', 'Realisation')
                      AND a.Object_Type = 'Component' AND b.Object_Type = 'Interface'
                    """));
            assertEquals("6", scalar(db, """
                    SELECT count(*) FROM t_diagramlinks l
                    JOIN t_connector c ON c.Connector_ID = l.ConnectorID
                    JOIN t_diagramobjects a ON a.Object_ID = c.Start_Object_ID AND a.Diagram_ID = l.DiagramID
                    JOIN t_diagramobjects b ON b.Object_ID = c.End_Object_ID AND b.Diagram_ID = l.DiagramID
                    WHERE l.Style LIKE '%SOID=' || substr(a.ObjectStyle, 6, 8) || ';%'
                      AND l.Style LIKE '%EOID=' || substr(b.ObjectStyle, 6, 8) || ';%'
                    """));
            assertEquals("Loan", scalar(db, """
                    SELECT o.Name FROM t_object o
                    JOIN t_operation m ON m.Object_ID = o.Object_ID
                    JOIN t_operationparams p ON p.OperationID = m.OperationID
                    WHERE m.Name = 'renew' AND p.Name = 'days' AND p.Type = 'Integer'
                    """));
            assertEquals("0..*", scalar(db, "SELECT DestCard FROM t_connector WHERE Name = 'borrows'"));
            assertEquals("ok", scalar(db, "PRAGMA integrity_check"));
            try (var statement = db.createStatement(); var rows = statement.executeQuery("PRAGMA foreign_key_check")) {
                assertFalse(rows.next());
            }
        }
    }

    private void noTemporaryFiles() throws IOException {
        try (var files = Files.list(temp)) {
            assertTrue(files.noneMatch(file -> file.getFileName().toString().startsWith(".ea-generator-")));
        }
    }
}

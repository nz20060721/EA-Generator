package io.eagenerator;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class CliTest {
    static final Path IR = Path.of("examples/use-case-ir.json");
    static final Path LEGACY = Path.of("examples/library.json");
    @TempDir Path temp;

    @Test
    void capabilitiesAdvertiseCommandsAndSchema() throws IOException {
        Reply reply = call("--json", "capabilities");
        JsonNode result = reply.ok();
        assertEquals("0.2.0", result.path("version").asText());
        assertEquals(1, result.path("irVersion").asInt());
        assertEquals("capabilities --schema", result.path("schemaCommand").asText());
        assertEquals(4, result.path("commands").size());
        assertEquals(3, result.path("formats").size());
        assertTrue(result.at("/formats/0/clientVerified").booleanValue());
        assertEquals("12.0.1209", result.at("/formats/0/verifiedClientVersions/0").asText());
        assertFalse(result.at("/formats/1/clientVerified").booleanValue());
        assertFalse(result.at("/formats/2/clientVerified").booleanValue());
        assertEquals(5, result.path("exitCodes").path("OUTPUT_EXISTS").asInt());
        JsonNode schema = call("capabilities", "--schema", "--json").ok().path("schema");
        assertEquals("https://json-schema.org/draft/2020-12/schema", schema.path("$schema").asText());
        assertEquals(2, schema.path("oneOf").size());
        assertEquals(schema, ModelInput.JSON.readTree(call("capabilities", "--schema").out()));
    }

    @Test
    void legacyAndIrBothReturnCanonicalModel() throws IOException {
        verifyCanonical(LEGACY, "legacy");
        verifyCanonical(IR, "ir");
    }

    private void verifyCanonical(Path input, String format) throws IOException {
        JsonNode result = call("validate", input.toString(), "--json").ok();
        assertEquals(format, result.path("inputFormat").asText());
        JsonNode model = result.path("model");
        assertEquals(1, model.path("irVersion").asInt());
        assertEquals("use-case", model.path("kind").asText());
        assertTrue(model.path("elements").size() >= 2);
        assertFalse(model.has("actors"));
        Path output = temp.resolve(format + ".json");
        ModelInput.JSON.writeValue(output.toFile(), model);
        assertEquals(model, call("validate", output.toString(), "--json").ok().path("model"));
    }

    @ParameterizedTest
    @CsvSource(value = {
            "\"to\": \"borrow\"|\"to\": \"missing\"|INVALID_MODEL|/relationships/0/to",
            "\"irVersion\": 1|\"irVersion\": 2|UNSUPPORTED_IR_VERSION|/irVersion",
            "\"id\": \"borrow\"|\"id\": \"reader\"|INVALID_MODEL|/elements/1/id",
            "\"kind\": \"actor\"|\"kind\": \"useCase\"|INVALID_MODEL|/elements",
            "\"name\": \"读者\"|\"name\": 42|INVALID_MODEL|/elements/0/name",
            "\"type\": \"include\"|\"type\": \"association\"|INVALID_MODEL|/relationships/1"
    }, delimiter = '|', quoteCharacter = '\'')
    void validatesReferencesTypesAndVersions(String before, String after, String code, String pointer)
            throws IOException {
        Path invalid = temp.resolve("invalid.json");
        Files.writeString(invalid, Files.readString(IR).replace(before, after));
        JsonNode failure = call("validate", invalid.toString(), "--json").error(3, code);
        assertEquals(pointer, failure.path("path").asText());
    }

    @Test
    void decimalOneHasTheSameMeaningAsIntegerOneInSchema() throws IOException {
        Path input = temp.resolve("decimal-version.json");
        Files.writeString(input, Files.readString(IR).replace("\"irVersion\": 1", "\"irVersion\": 1.0"));
        assertEquals(1, call("validate", input.toString(), "--json").ok().at("/model/irVersion").asInt());
    }

    @Test
    void rejectsDuplicateMembersAndTrailingDocuments() throws IOException {
        Path invalid = temp.resolve("invalid.json");
        Files.writeString(invalid, "{\"model\": \"one\", \"model\": \"two\"}");
        call("validate", invalid.toString(), "--json").error(3, "INVALID_JSON");
        Files.writeString(invalid, Files.readString(IR) + "{}");
        call("validate", invalid.toString(), "--json").error(3, "INVALID_JSON");
    }

    @Test
    void reversedAssociationCannotDuplicateAnExistingLink() throws IOException {
        Path invalid = temp.resolve("duplicate.json");
        Files.writeString(invalid, Files.readString(IR).replace(
                "\"relationships\": [", "\"relationships\": ["
                        + "{\"type\":\"association\",\"from\":\"borrow\",\"to\":\"reader\"},"));
        JsonNode failure = call("validate", invalid.toString(), "--json").error(3, "INVALID_MODEL");
        assertEquals("/relationships/1", failure.path("path").asText());
    }

    @Test
    void returnsStableUsageAndFileErrorCodes() throws IOException {
        call("--json").error(2, "USAGE");
        call("wat", "--json").error(2, "USAGE");
        call("generate", IR.toString(), "--output", "out.qea", "--template", "base.qea",
                "--format", "eap", "--json").error(2, "USAGE");
        call("validate", temp.resolve("missing.json").toString(), "--json").error(1, "IO_ERROR");
        call("inspect", temp.resolve("missing.qea").toString(), "--json").error(1, "IO_ERROR");
        assertEquals(0, call("--help").status());
    }

    static Reply call(String... args) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        try (PrintStream stdout = new PrintStream(out, true, StandardCharsets.UTF_8);
             PrintStream stderr = new PrintStream(err, true, StandardCharsets.UTF_8)) {
            int status = Main.run(args, stdout, stderr);
            return new Reply(status, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
        }
    }

    record Reply(int status, String out, String err) {
        private JsonNode json() throws IOException {
            assertEquals("", err);
            assertEquals(1, out.lines().count(), out);
            JsonNode json = ModelInput.JSON.readTree(out);
            assertEquals(1, json.path("apiVersion").asInt());
            return json;
        }

        JsonNode ok() throws IOException {
            assertEquals(0, status, out + err);
            JsonNode json = json();
            assertTrue(json.path("ok").asBoolean(), out);
            return json.path("result");
        }

        JsonNode error(int expected, String code) throws IOException {
            assertEquals(expected, status, out + err);
            JsonNode json = json();
            assertTrue(json.path("ok").isBoolean(), out);
            assertFalse(json.path("ok").asBoolean(), out);
            assertEquals(code, json.at("/error/code").asText(), out);
            return json.path("error");
        }
    }
}

package io.eagenerator;

import com.fasterxml.jackson.core.JsonProcessingException;
import io.eagenerator.RepositoryBackend.Format;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.eagenerator.CliFailure.Code.*;

public final class Main {
    private static final int API_VERSION = 1;
    private static final String USAGE_TEXT = """
            java -jar ea-generator.jar capabilities [--schema] [--json]
            java -jar ea-generator.jar validate MODEL.json [--json]
            java -jar ea-generator.jar generate MODEL.json --template BASE --output PROJECT [--format eap|qea|qeax] [--json]
            java -jar ea-generator.jar generate MODEL.json BASE PROJECT [--json]
            java -jar ea-generator.jar inspect PROJECT.eap[x]|PROJECT.qea[x] [--json]
            """.stripTrailing();

    private record Outcome(Object data, String text) {}

    public static void main(String[] args) {
        int status = run(args, new PrintStream(System.out, true, StandardCharsets.UTF_8),
                new PrintStream(System.err, true, StandardCharsets.UTF_8));
        if (status != 0) System.exit(status);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        List<String> words = new ArrayList<>(Arrays.asList(args));
        boolean json = words.removeIf("--json"::equals);
        String command = words.isEmpty() ? null : words.remove(0);
        try {
            if (command == null) throw usage("A command is required.");
            Outcome outcome = switch (command) {
                case "capabilities" -> capabilities(words);
                case "validate" -> validate(singlePath(words, command));
                case "generate" -> generate(words);
                case "inspect" -> inspect(singlePath(words, command));
                case "--help", "-h" -> {
                    if (!words.isEmpty()) throw usage("Help takes no arguments.");
                    yield new Outcome(Map.of("usage", USAGE_TEXT), USAGE_TEXT);
                }
                default -> throw usage("Unknown command: " + command);
            };
            out.println(json ? encode(envelope(command, "result", outcome.data())) : outcome.text());
            return 0;
        } catch (CliFailure e) {
            return error(command, json, out, err, e);
        } catch (InvalidPathException e) {
            return error(command, json, out, err, usage(e.getMessage()));
        } catch (IOException e) {
            return error(command, json, out, err, new CliFailure(IO_ERROR, e.getMessage()));
        }
    }

    private static Outcome validate(Path model) throws IOException {
        ModelInput.Parsed parsed = ModelInput.read(model);
        return new Outcome(Map.of("inputFormat", parsed.inputFormat(), "model", parsed.model().canonical()),
                "Valid model (" + parsed.inputFormat() + "): "
                        + (UmlModel.PROJECT.equals(parsed.model().kind())
                           ? parsed.model().model() + " (" + parsed.model().diagrams().size() + " diagrams)"
                           : parsed.model().diagrams().get(0).diagram()));
    }

    private static Outcome generate(List<String> words) throws IOException {
        if (words.isEmpty() || words.get(0).startsWith("--")) throw usage("generate requires a model path.");
        Path model = Path.of(words.get(0));
        Path template;
        Path output;
        String explicitFormat = null;
        if (words.size() == 3 && words.subList(1, 3).stream().noneMatch(word -> word.startsWith("--"))) {
            template = Path.of(words.get(1));
            output = Path.of(words.get(2));
        } else {
            Map<String, String> options = new LinkedHashMap<>();
            for (int i = 1; i < words.size(); i += 2) {
                String name = words.get(i);
                if (!List.of("--template", "--output", "--format").contains(name)) {
                    throw usage("Unknown generate option: " + name);
                }
                if (i + 1 >= words.size() || words.get(i + 1).startsWith("--")) {
                    throw usage("Missing value for " + name + ".");
                }
                if (options.putIfAbsent(name, words.get(i + 1)) != null) {
                    throw usage("Duplicate option: " + name);
                }
            }
            if (!options.containsKey("--template") || !options.containsKey("--output")) {
                throw usage("generate requires --template and --output.");
            }
            template = Path.of(options.get("--template"));
            output = Path.of(options.get("--output"));
            explicitFormat = options.get("--format");
        }
        Format format = Format.forPath(output, false);
        if (explicitFormat != null && Format.named(explicitFormat) != format) {
            throw usage("The output extension must match --format " + explicitFormat + ".");
        }
        UmlModel input = ModelInput.read(model).model();
        Path written = format.open().generate(input, template, output);
        return new Outcome(Map.of("format", format.id(), "backend", format.backend, "output", written.toString()),
                "Created " + written);
    }

    private static Outcome inspect(Path file) throws IOException {
        Format format = Format.forPath(file, true);
        if (!Files.isRegularFile(file)) throw new IOException("Project file does not exist: " + file);
        RepositoryBackend.Inspection inspection = format.open().inspect(file);
        StringBuilder display = new StringBuilder("Format: ").append(inspection.storageFormat())
                .append(" | tables: ").append(inspection.tableCount());
        inspection.tables().forEach((name, count) -> display.append(System.lineSeparator()).append(name)
                .append(": ").append(count == null ? "missing" : count));
        for (var diagram : inspection.diagrams()) {
            display.append(System.lineSeparator()).append("Diagram ").append(diagram.id())
                    .append(" [").append(diagram.eaType()).append("] ").append(diagram.name())
                    .append(" (package ").append(diagram.packageId()).append(')');
        }
        return new Outcome(Map.of("format", format.id(), "backend", format.backend,
                "storageFormat", inspection.storageFormat(), "tableCount", inspection.tableCount(),
                "tables", inspection.tables(), "diagrams", inspection.diagrams()), display.toString());
    }

    private static Outcome capabilities(List<String> words) throws IOException {
        if (words.equals(List.of("--schema"))) {
            try (var input = Main.class.getResourceAsStream(ModelInput.SCHEMA)) {
                if (input == null) throw new IOException("The model schema was not packaged.");
                var schema = ModelInput.JSON.readTree(input);
                return new Outcome(Map.of("schema", schema),
                        ModelInput.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(schema));
            }
        }
        if (!words.isEmpty()) throw usage("Unknown capabilities arguments.");
        var formats = Arrays.stream(Format.values()).map(format -> Map.of(
                "format", format.id(), "backend", format.backend, "templateRequired", true,
                "inspectExtensions", format == Format.EAP ? List.of(".eap", ".eapx") : List.of(format.extension),
                "clientVerified", format == Format.EAP,
                "verifiedClientVersions", format == Format.EAP ? List.of("12.0.1209") : List.of())).toList();
        Map<String, Integer> errorCodes = new LinkedHashMap<>();
        for (CliFailure.Code code : CliFailure.Code.values()) errorCodes.put(code.name(), code.exit);
        String version = Main.class.getPackage().getImplementationVersion();
        if (version == null) version = "0.3.0";
        return new Outcome(Map.of("version", version, "irVersion", UmlModel.VERSION, "json", true,
                "commands", List.of("generate", "validate", "inspect", "capabilities"),
                "formats", formats, "exitCodes", errorCodes, "schemaCommand", "capabilities --schema",
                "diagramKinds", Arrays.stream(UmlModel.DiagramKind.values()).map(kind -> kind.id).toList(),
                "multiDiagram", true),
                "EA Generator " + version + " | IR 1 | Use case, class, and component diagrams | Multi-diagram projects"
                        + System.lineSeparator() + USAGE_TEXT);
    }

    private static Path singlePath(List<String> words, String command) {
        if (words.size() != 1 || words.get(0).startsWith("--")) throw usage(command + " requires one file path.");
        return Path.of(words.get(0));
    }

    private static CliFailure usage(String message) {
        return new CliFailure(USAGE, message);
    }

    private static int error(String command, boolean json, PrintStream out, PrintStream err, CliFailure failure) {
        String message = failure.getMessage() == null ? failure.code.name() : failure.getMessage();
        if (json) {
            Map<String, String> details = new LinkedHashMap<>();
            details.put("code", failure.code.name());
            details.put("message", message);
            if (failure.path != null) details.put("path", failure.path);
            out.println(encode(envelope(command, "error", details)));
        } else {
            err.println("Error: " + message);
            if (failure.code == USAGE) err.println(USAGE_TEXT);
        }
        return failure.code.exit;
    }

    private static Map<String, Object> envelope(String command, String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("apiVersion", API_VERSION);
        body.put("ok", key.equals("result"));
        body.put("command", command);
        body.put(key, value);
        return body;
    }

    private static String encode(Object value) {
        try {
            return ModelInput.JSON.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize the CLI response.", e);
        }
    }
}

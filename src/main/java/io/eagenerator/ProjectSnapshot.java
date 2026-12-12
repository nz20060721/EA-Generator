package io.eagenerator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static io.eagenerator.ModelInput.JSON;

record ProjectSnapshot(int snapshotVersion, String format, Map<String, Table> tables) {
    record Column(String name, String storageType) {}
    record Table(List<Column> columns, List<JsonNode> rows) {
        Table {
            if (columns == null || rows == null || rows.stream().anyMatch(row -> row == null || !row.isObject())) {
                throw new IllegalArgumentException("A table requires column definitions and JSON object rows.");
            }
            columns = List.copyOf(columns);
            rows = rows.stream().sorted(Comparator.comparing(JsonNode::toString)).toList();
        }
    }

    ProjectSnapshot {
        if (snapshotVersion != 1 || !List.of("jet4", "sqlite").contains(java.util.Objects.toString(format, ""))
                || tables == null || tables.values().stream().anyMatch(java.util.Objects::isNull)
                || !tables.keySet().containsAll(RepositoryBackend.MODEL_TABLES)) {
            throw new IllegalArgumentException("Unsupported version or incomplete project snapshot.");
        }
        tables = java.util.Collections.unmodifiableMap(new TreeMap<>(tables));
    }

    ProjectSnapshot(String format, Map<String, Table> tables) {
        this(1, format, tables);
    }

    static ProjectSnapshot read(Path path) throws IOException {
        return RepositoryBackend.Format.forPath(path, true).open().snapshot(path);
    }

    List<JsonNode> rows(String table) {
        Table value = tables.get(table);
        return value == null ? List.of() : value.rows;
    }

    static JsonNode scalar(Object value) {
        if (value == null) return JSON.nullNode();
        if (value instanceof byte[] bytes) {
            return JSON.createObjectNode().put("$base64", java.util.Base64.getEncoder().encodeToString(bytes));
        }
        if (value instanceof Float || value instanceof Double) {
            double number = ((Number) value).doubleValue();
            if (!Double.isFinite(number)) return JSON.createObjectNode().put("$float", value.toString());
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof String) return JSON.valueToTree(value);
        if (value instanceof java.util.Date date) return JSON.createObjectNode().put("$instant", date.toInstant().toString());
        if (value instanceof java.time.temporal.TemporalAccessor date) {
            return JSON.createObjectNode().put("$date", date.toString());
        }
        throw new CliFailure(CliFailure.Code.UNSUPPORTED_FEATURE, "Unsupported database value: " + value.getClass().getSimpleName());
    }

    String revision() {
        return digest(JSON.valueToTree(this).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    static ObjectNode diff(ProjectSnapshot before, ProjectSnapshot after) {
        var result = JSON.createObjectNode().put("beforeRevision", before.revision()).put("afterRevision", after.revision());
        var changes = result.putArray("changes");
        var names = new java.util.TreeSet<>(before.tables.keySet());
        names.addAll(after.tables.keySet());
        for (String name : names) {
            Table left = before.tables.get(name);
            Table right = after.tables.get(name);
            if (left == null || right == null || !left.columns.equals(right.columns)) {
                var change = changes.addObject().put("table", name).put("kind", "schema");
                change.set("before", left == null ? JSON.nullNode() : JSON.valueToTree(left.columns));
                change.set("after", right == null ? JSON.nullNode() : JSON.valueToTree(right.columns));
            }
            compareRows(name, before.rows(name), after.rows(name), changes);
        }
        result.put("equal", changes.isEmpty());
        return result;
    }

    private static void compareRows(String table, List<JsonNode> before, List<JsonNode> after, ArrayNode changes) {
        var left = group(table, before);
        var right = group(table, after);
        var keys = new java.util.TreeSet<>(left.keySet());
        keys.addAll(right.keySet());
        for (String key : keys) {
            List<JsonNode> old = left.getOrDefault(key, List.of());
            List<JsonNode> next = right.getOrDefault(key, List.of());
            if (old.equals(next)) continue;
            var change = changes.addObject().put("table", table).put("key", key)
                    .put("kind", old.isEmpty() ? "add" : next.isEmpty() ? "remove" : "modify");
            change.set("before", JSON.valueToTree(old));
            change.set("after", JSON.valueToTree(next));
        }
    }

    private static Map<String, List<JsonNode>> group(String table, List<JsonNode> rows) {
        Map<String, List<JsonNode>> keys = new TreeMap<>();
        for (JsonNode row : rows) {
            String guid = row.path("ea_guid").asText("");
            String key = !guid.isEmpty() ? lower(guid) : switch (table) {
                case "t_diagramobjects" -> composite(row, "diagram_id", "object_id");
                case "t_diagramlinks" -> composite(row, "diagramid", "connectorid");
                default -> row.toString();
            };
            keys.computeIfAbsent(key, unused -> new ArrayList<>()).add(row);
        }
        return keys;
    }

    private static String composite(JsonNode row, String first, String second) {
        return JSON.createArrayNode().add(row.path(first)).add(row.path(second)).toString();
    }
}

package io.eagenerator;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.type.LogicalType;
import io.eagenerator.UseCaseModel.Element;
import io.eagenerator.UseCaseModel.Relationship;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static io.eagenerator.CliFailure.Code.*;
import static io.eagenerator.UseCaseModel.*;

final class ModelInput {
    static final String SCHEMA = "/schema/ea-generator-use-case.schema.json";
    static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .withCoercionConfig(LogicalType.Textual, config -> config
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail))
            .build();

    record Parsed(String inputFormat, UseCaseModel model) {}
    private record Legacy(String model, String packageName, String diagram,
                          List<LegacyElement> actors, List<LegacyElement> useCases,
                          List<Relationship> relationships) {}
    private record LegacyElement(String id, String name, String notes) {}

    static Parsed read(Path file) throws IOException {
        JsonNode root;
        try (var input = Files.newInputStream(file)) {
            root = JSON.readTree(input);
        } catch (JsonProcessingException e) {
            throw new CliFailure(INVALID_JSON, e.getOriginalMessage());
        }
        if (root == null || root.isMissingNode()) {
            throw new CliFailure(INVALID_JSON, "The model file is empty.");
        }
        if (!root.isObject()) {
            throw invalid("", "The JSON root must be an object.");
        }

        try {
            return root.has("irVersion") || root.has("kind") || root.has("elements")
                    ? readIr(root) : readLegacy(root);
        } catch (JsonMappingException e) {
            String path = e.getPath().stream()
                    .map(ref -> ref.getFieldName() == null ? Integer.toString(ref.getIndex())
                            : ref.getFieldName().replace("~", "~0").replace("/", "~1"))
                    .collect(Collectors.joining("/", "/", ""));
            throw invalid(e.getPath().isEmpty() ? "" : path, e.getOriginalMessage());
        }
    }

    private static Parsed readIr(JsonNode root) throws JsonProcessingException {
        JsonNode version = root.path("irVersion");
        // JSON Schema treats 1 and 1.0 as the same integer value.
        if (!version.isNumber()) {
            throw invalid("/irVersion", "irVersion must be the number 1.");
        }
        if (version.decimalValue().compareTo(BigDecimal.ONE) != 0) {
            throw new CliFailure(UNSUPPORTED_IR_VERSION, "Supported IR version: 1.", "/irVersion");
        }
        if (!KIND.equals(root.path("kind").textValue())) {
            throw invalid("/kind", "kind must be use-case.");
        }
        if (!root.path("elements").isArray()) {
            throw invalid("/elements", "elements must be an array.");
        }
        if (!root.path("relationships").isArray()) {
            throw invalid("/relationships", "relationships must be an array.");
        }
        Ir input = JSON.treeToValue(root, Ir.class);
        Map<String, String> kinds = new HashMap<>();
        for (int i = 0; i < input.elements().size(); i++) {
            index(input.elements().get(i), "/elements/" + i, kinds);
        }
        if (!kinds.containsValue(ACTOR) || !kinds.containsValue(USE_CASE)) {
            throw invalid("/elements", "At least one actor and one use case are required.");
        }
        return finish("ir", input.model(), input.packageName(), input.diagram(),
                input.elements(), input.relationships(), kinds);
    }

    private record Ir(JsonNode irVersion, String kind, String model, String packageName, String diagram,
                      List<Element> elements, List<Relationship> relationships) {}

    private static Parsed readLegacy(JsonNode root) throws JsonProcessingException {
        Legacy input = JSON.treeToValue(root, Legacy.class);
        List<Element> elements = new ArrayList<>();
        Map<String, String> kinds = new HashMap<>();
        addLegacy(input.actors(), "/actors", ACTOR, elements, kinds);
        addLegacy(input.useCases(), "/useCases", USE_CASE, elements, kinds);
        return finish("legacy", input.model(), input.packageName(), input.diagram(),
                elements, input.relationships(), kinds);
    }

    private static void addLegacy(List<LegacyElement> group, String path, String kind,
                                  List<Element> elements, Map<String, String> kinds) {
        if (group == null || group.isEmpty()) {
            throw invalid(path, "An array with at least one element is required.");
        }
        for (int i = 0; i < group.size(); i++) {
            LegacyElement entry = group.get(i);
            Element element = entry == null ? null : new Element(entry.id(), kind, entry.name(), entry.notes());
            index(element, path + "/" + i, kinds);
            elements.add(element);
        }
    }

    private static void index(Element element, String path, Map<String, String> kinds) {
        if (element == null) {
            throw invalid(path, "An element must be an object.");
        }
        if (element.id() == null || element.id().isBlank() || !element.id().equals(element.id().strip())) {
            throw invalid(path + "/id", "An ID must be nonempty and have no surrounding whitespace.");
        }
        if (!ACTOR.equals(element.kind()) && !USE_CASE.equals(element.kind())) {
            throw invalid(path + "/kind", "Element kind must be actor or useCase.");
        }
        requireName(element.name(), path + "/name");
        if (kinds.putIfAbsent(element.id(), element.kind()) != null) {
            throw invalid(path + "/id", "Duplicate element ID: " + element.id());
        }
    }

    private static Parsed finish(String format, String model, String packageName, String diagram,
                                 List<Element> elements, List<Relationship> links, Map<String, String> kinds) {
        requireName(model, "/model");
        requireName(packageName, "/packageName");
        requireName(diagram, "/diagram");
        if (links == null) {
            throw invalid("/relationships", "relationships must be an array (use [] for none).");
        }
        Set<Relationship> seen = new HashSet<>();
        for (int i = 0; i < links.size(); i++) {
            Relationship link = links.get(i);
            String path = "/relationships/" + i;
            if (link == null) {
                throw invalid(path, "A relationship must be an object.");
            }
            if (link.from() == null || !kinds.containsKey(link.from())) {
                throw invalid(path + "/from", "Source ID must identify an element.");
            }
            if (link.to() == null || !kinds.containsKey(link.to()) || link.from().equals(link.to())) {
                throw invalid(path + "/to", "Target ID must identify a different element.");
            }
            boolean fromActor = ACTOR.equals(kinds.get(link.from()));
            boolean toActor = ACTOR.equals(kinds.get(link.to()));
            Relationship key = link;
            if ("association".equals(link.type())) {
                if (fromActor == toActor) {
                    throw invalid(path, "association requires an actor and a use case.");
                }
                if (toActor) {
                    key = new Relationship(link.type(), link.to(), link.from());
                }
            } else if ("include".equals(link.type()) || "extend".equals(link.type())) {
                if (fromActor || toActor) {
                    throw invalid(path, link.type() + " requires two use cases.");
                }
            } else {
                throw invalid(path + "/type", "Relationship type must be association, include, or extend.");
            }
            if (!seen.add(key)) {
                throw invalid(path, "Duplicate relationship.");
            }
        }
        return new Parsed(format, new UseCaseModel(VERSION, KIND, model, packageName, diagram, elements, links));
    }

    private static void requireName(String name, String path) {
        if (name == null || name.isBlank() || name.length() > 255 || name.codePoints().anyMatch(Character::isISOControl)) {
            throw invalid(path, "Expected a name of 1 to 255 UTF-16 code units without control characters.");
        }
    }

    private static CliFailure invalid(String path, String message) {
        return new CliFailure(INVALID_MODEL, message, path);
    }
}

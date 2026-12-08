package io.eagenerator;

import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.type.LogicalType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

record UseCaseModel(String model, String packageName, String diagram,
                    List<Element> actors, List<Element> useCases, List<Relationship> relationships) {
    record Element(String id, String name, String notes) {}
    record Relationship(String type, String from, String to) {}

    static UseCaseModel read(Path path) throws IOException {
        var mapper = JsonMapper.builder()
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .withCoercionConfig(LogicalType.Textual, config -> config
                        .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                        .setCoercion(CoercionInputShape.Float, CoercionAction.Fail))
                .build();
        try (InputStream input = Files.newInputStream(path)) {
            UseCaseModel model = mapper.readValue(input, UseCaseModel.class);
            if (model == null) {
                throw new IllegalArgumentException("The JSON root must be an object.");
            }
            model.validate();
            return model;
        }
    }

    private void validate() {
        requireName(model, "model");
        requireName(packageName, "packageName");
        requireName(diagram, "diagram");
        Map<String, Boolean> actorById = new HashMap<>();
        indexElements(actors, "actors", true, actorById);
        indexElements(useCases, "useCases", false, actorById);
        if (relationships == null) {
            throw new IllegalArgumentException("relationships must be an array (use [] for none).");
        }
        Set<Relationship> existing = new HashSet<>();
        for (Relationship link : relationships) {
            if (link == null || link.type() == null || !actorById.containsKey(link.from())
                    || !actorById.containsKey(link.to()) || link.from().equals(link.to())) {
                throw new IllegalArgumentException("Relationship needs a type and two distinct element IDs: " + link);
            }
            boolean sourceIsActor = actorById.get(link.from());
            boolean targetIsActor = actorById.get(link.to());
            Relationship canonical = link;
            switch (link.type()) {
                case "association" -> {
                    if (sourceIsActor == targetIsActor) {
                        throw new IllegalArgumentException("association requires an actor and a use case: " + link);
                    }
                    if (targetIsActor) {
                        canonical = new Relationship(link.type(), link.to(), link.from());
                    }
                }
                case "include", "extend" -> {
                    if (sourceIsActor || targetIsActor) {
                        throw new IllegalArgumentException(link.type() + " requires two use cases: " + link);
                    }
                }
                default -> throw new IllegalArgumentException("Unknown relationship type: " + link.type());
            }
            if (!existing.add(canonical)) {
                throw new IllegalArgumentException("Duplicate relationship: " + link);
            }
        }
    }

    private static void indexElements(List<Element> values, String group, boolean actor,
                                      Map<String, Boolean> actorById) {
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException(group + " must contain at least one element.");
        }
        for (Element element : values) {
            if (element == null || element.id() == null || element.id().isBlank()
                    || !element.id().equals(element.id().strip())) {
                throw new IllegalArgumentException(group + " contains an invalid element ID.");
            }
            requireName(element.name(), group + "." + element.id() + ".name");
            if (actorById.putIfAbsent(element.id(), actor) != null) {
                throw new IllegalArgumentException("Duplicate element ID: " + element.id());
            }
        }
    }

    private static void requireName(String name, String field) {
        if (name == null || name.isBlank() || name.length() > 255 || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " must be a single-line name of 1 to 255 characters.");
        }
    }
}

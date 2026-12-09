package io.eagenerator;

import java.util.List;

record UseCaseModel(int irVersion, String kind, String model, String packageName, String diagram,
                    List<Element> elements, List<Relationship> relationships) {
    static final int VERSION = 1;
    static final String KIND = "use-case";
    static final String ACTOR = "actor";
    static final String USE_CASE = "useCase";

    UseCaseModel {
        elements = List.copyOf(elements);
        relationships = List.copyOf(relationships);
    }

    record Element(String id, String kind, String name, String notes) {}
    record Relationship(String type, String from, String to) {}
}

package io.eagenerator;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

record UmlModel(int irVersion, String kind, String model, List<Diagram> diagrams) {
    static final int VERSION = 1;
    static final String PROJECT = "project";
    static final String ACTOR = "actor";
    static final String USE_CASE = "useCase";
    static final String CLASS = "class";
    static final String COMPONENT = "component";
    static final String INTERFACE = "interface";

    UmlModel {
        diagrams = List.copyOf(diagrams);
    }

    enum DiagramKind {
        USE_CASE_DIAGRAM("use-case", "Use Case", Set.of(ACTOR, USE_CASE), Set.of("association", "include", "extend")),
        CLASS_DIAGRAM("class", "Logical", Set.of(CLASS), Set.of("association")),
        COMPONENT_DIAGRAM("component", "Component", Set.of(COMPONENT, INTERFACE), Set.of("dependency", "realization"));

        final String id;
        final String eaType;
        final Set<String> elementKinds;
        final Set<String> relationshipTypes;

        DiagramKind(String id, String eaType, Set<String> elementKinds, Set<String> relationshipTypes) {
            this.id = id;
            this.eaType = eaType;
            this.elementKinds = elementKinds;
            this.relationshipTypes = relationshipTypes;
        }

        static DiagramKind fromId(String id) {
            return Arrays.stream(values()).filter(kind -> kind.id.equals(id)).findFirst().orElse(null);
        }
    }

    record Diagram(String kind, String packageName, String diagram, List<Element> elements,
                   List<Relationship> relationships) {}

    record SingleDiagram(int irVersion, String kind, String model, String packageName, String diagram,
                         List<Element> elements, List<Relationship> relationships) {}

    Object canonical() {
        if (PROJECT.equals(kind)) return this;
        Diagram only = diagrams.get(0);
        return new SingleDiagram(irVersion, kind, model, only.packageName(), only.diagram(),
                only.elements(), only.relationships());
    }

    record Element(String id, String kind, String name, String notes,
                   @JsonInclude(NON_NULL) List<Attribute> attributes,
                   @JsonInclude(NON_NULL) List<Operation> operations) {
        int memberCount() {
            return (attributes == null ? 0 : attributes.size()) + (operations == null ? 0 : operations.size());
        }
    }

    record Attribute(String name, String type) {}

    record Operation(String name, String type, @JsonInclude(NON_NULL) List<Parameter> parameters) {}

    record Parameter(String name, String type) {}

    record Relationship(String type, String from, String to,
                        @JsonInclude(NON_NULL) String name,
                        @JsonInclude(NON_NULL) String sourceMultiplicity,
                        @JsonInclude(NON_NULL) String targetMultiplicity) {}
}

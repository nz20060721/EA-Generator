package io.eagenerator;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static io.eagenerator.DiagramLayout.Bounds;
import static io.eagenerator.UmlModel.*;

final class LayoutReference {
    static final LayoutReference EMPTY = new LayoutReference(Map.of());

    private record Key(String packageName, String diagram, String eaType) {}

    private record Placement(String type, int subtype, Bounds bounds) {}

    private record View(String guid, Map<String, Placement> elements, Set<String> duplicates) {
        View(String guid) { this(guid, new HashMap<>(), new HashSet<>()); }

        void add(String id, Placement placement) {
            if (elements.putIfAbsent(id, placement) != null) duplicates.add(id);
        }

        Placement find(String id) { return duplicates.contains(id) ? null : elements.get(id); }
    }

    private final Map<Key, View> views;

    private LayoutReference(Map<Key, View> views) { this.views = views; }

    static LayoutReference read(ProjectSnapshot snapshot) {
        var packages = new HashMap<Long, String>();
        for (var row : snapshot.rows("t_package")) {
            packages.put(row.path("package_id").asLong(), row.path("name").textValue());
        }
        var objects = new HashMap<Long, JsonNode>();
        for (var row : snapshot.rows("t_object")) objects.put(row.path("object_id").asLong(), row);

        var byId = new HashMap<Long, View>();
        var views = new HashMap<Key, View>();
        var ambiguous = new HashSet<Key>();
        for (var row : snapshot.rows("t_diagram")) {
            String type = row.path("diagram_type").asText();
            DiagramKind kind = DiagramKind.fromEaType(type);
            if (kind == null || !kind.supportsLayout()) continue;
            String owner = packages.get(row.path("package_id").asLong());
            String name = row.path("name").textValue();
            String guid = row.path("ea_guid").textValue();
            if (owner == null || name == null || guid == null || guid.isBlank()) continue;
            var key = new Key(owner, name, type);
            var view = new View(guid);
            if (views.putIfAbsent(key, view) != null) ambiguous.add(key);
            byId.put(row.path("diagram_id").asLong(), view);
        }
        views.keySet().removeAll(ambiguous);
        for (var row : snapshot.rows("t_diagramobjects")) {
            View view = byId.get(row.path("diagram_id").asLong());
            JsonNode object = objects.get(row.path("object_id").asLong());
            if (view == null || object == null) continue;
            String guid = object.path("ea_guid").textValue();
            Bounds bounds = bounds(row);
            // Count repeated instances even if one of the rectangles is invalid.
            if (guid != null && !guid.isBlank()) view.add(guid.toUpperCase(Locale.ROOT),
                    new Placement(object.path("object_type").asText(), object.path("ntype").asInt(), bounds));
        }
        return new LayoutReference(views);
    }

    Map<String, Bounds> forDiagram(Diagram diagram, DiagramKind kind) {
        View view = views.get(new Key(diagram.packageName(), diagram.diagram(), kind.eaType));
        if (view == null) return Map.of();
        var result = new HashMap<String, Bounds>();
        for (Element element : diagram.elements()) {
            Placement previous = view.find(EaModelWriter.elementGuid(view.guid, element.id()));
            if (previous == null) previous = view.find(element.id().toUpperCase(Locale.ROOT));
            var type = NativeUml.node(kind, element.kind());
            if (previous != null && previous.bounds != null && type.name().equals(previous.type)
                    && type.subtype() == previous.subtype) result.put(element.id(), previous.bounds);
        }
        return result;
    }

    private static Bounds bounds(JsonNode row) {
        for (String name : new String[]{"rectleft", "recttop", "rectright", "rectbottom"}) {
            var value = row.path(name);
            if (!value.isIntegralNumber() || !value.canConvertToInt()) return null;
        }
        long x = row.path("rectleft").asInt();
        long y = -row.path("recttop").asLong();
        long right = row.path("rectright").asInt();
        long bottom = -row.path("rectbottom").asLong();
        long width = right - x;
        long height = bottom - y;
        if (x < -Integer.MAX_VALUE || y < -Integer.MAX_VALUE || bottom > Integer.MAX_VALUE
                || width < 1 || height < 1 || width > Integer.MAX_VALUE || height > Integer.MAX_VALUE) return null;
        return new Bounds((int) x, (int) y, (int) width, (int) height);
    }
}

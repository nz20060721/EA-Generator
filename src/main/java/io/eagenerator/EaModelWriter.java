package io.eagenerator;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static io.eagenerator.UmlModel.*;
import static io.eagenerator.DiagramLayout.Bounds;

final class EaModelWriter {
    interface Tables {
        int updateRoot(String name, LocalDateTime now) throws IOException;

        int insert(String table, String idColumn, Map<String, Object> values) throws IOException;

        default void append(String table, Map<String, Object> values) throws IOException {
            insert(table, null, values);
        }
    }

    private record PlacedElement(int objectId, String diagramUid, int centerX) {}

    private record DiagramLocation(int id, int packageId, String guid, LocalDateTime now) {}

    private static final int DIAGRAM_TOP = 70;

    private record PackagePosition(int id, int diagrams) {}

    static void write(Tables tables, UmlModel model, LayoutReference reference) throws IOException {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        int rootId = tables.updateRoot(model.model(), now);
        Map<String, PackagePosition> packages = new LinkedHashMap<>();
        for (Diagram diagram : model.diagrams()) {
            PackagePosition position = packages.get(diagram.packageName());
            if (position == null) {
                position = new PackagePosition(
                        createPackage(tables, diagram.packageName(), rootId, packages.size() + 1, now), 0);
            }
            var next = new PackagePosition(position.id(), position.diagrams() + 1);
            packages.put(diagram.packageName(), next);
            writeDiagram(tables, diagram, next, now, reference);
        }
    }

    private static int createPackage(Tables tables, String name, int rootId, int position, LocalDateTime now)
            throws IOException {
        String packageGuid = guid();
        int packageId = tables.insert("t_package", "Package_ID", fields(
                "Name", name, "Parent_ID", rootId, "ea_guid", packageGuid,
                "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", position,
                "PackageFlags", "isModel=1;VICON=1;", "BatchSave", 0, "BatchLoad", 0));
        Map<String, Object> packageObject = objectFields("Package", name, rootId, packageGuid, now, position);
        packageObject.put("PDATA1", Integer.toString(packageId));
        tables.insert("t_object", "Object_ID", packageObject);
        return packageId;
    }

    private static void writeDiagram(Tables tables, Diagram diagram, PackagePosition location, LocalDateTime now,
                                     LayoutReference reference)
            throws IOException {
        DiagramKind kind = DiagramKind.fromId(diagram.kind());
        boolean useCase = kind == DiagramKind.USE_CASE_DIAGRAM;
        String data = "HideRel=0;ShowSN=0;ShowIcons=1;";
        String style = "TConnectorNotation=UML 2.1;TExplicitNavigability=0;";
        if (kind == DiagramKind.CLASS_DIAGRAM) {
            data += "OpParams=1;HideAtts=0;HideOps=0;";
            style += "ShowOpRetType=1;";
        }
        if (kind == DiagramKind.SEQUENCE_DIAGRAM) style += "SeqTopMargin=50;";
        String diagramGuid = guid();
        int diagramId = tables.insert("t_diagram", "Diagram_ID", fields(
                "ParentID", 0, "Package_ID", location.id(), "Diagram_Type", kind.eaType, "Name", diagram.diagram(),
                "ea_guid", diagramGuid, "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", location.diagrams(),
                "Orientation", useCase ? "P" : "L", "Scale", 100, "cx", useCase ? 780 : 1120,
                "cy", useCase ? 1138 : 794, "ShowDetails", 0,
                "AttPub", true, "AttPri", true, "AttPro", true, "ShowPackageContents", true,
                "PDATA", data, "StyleEx", style));
        var context = new DiagramLocation(diagramId, location.id(), diagramGuid, now);
        Map<String, Bounds> bounds = kind.supportsLayout()
                ? DiagramLayout.arrange(diagram, kind, reference.forDiagram(diagram, kind)) : Map.of();
        Map<String, PlacedElement> placed = switch (kind) {
            case USE_CASE_DIAGRAM, CLASS_DIAGRAM, COMPONENT_DIAGRAM -> placeLayout(tables, diagram, kind, context, bounds);
            case SEQUENCE_DIAGRAM -> placeSequence(tables, diagram, context);
            case ACTIVITY_DIAGRAM -> placeActivity(tables, diagram, context);
            default -> placeStructuralElements(tables, diagram, kind, context);
        };
        List<Integer> lineStyles = kind.supportsLayout() ? DiagramLayout.lineStyles(diagram, bounds) : List.of();
        for (int i = 0; i < diagram.relationships().size(); i++) {
            Relationship link = diagram.relationships().get(i);
            connect(tables, diagramId, link, placed.get(link.from()), placed.get(link.to()), i + 1,
                    lineStyles.isEmpty() ? DiagramLayout.CUSTOM : lineStyles.get(i));
        }
    }

    private static Map<String, PlacedElement> placeLayout(Tables tables, Diagram diagram, DiagramKind kind,
            DiagramLocation location, Map<String, Bounds> bounds) throws IOException {
        Map<String, PlacedElement> placed = new HashMap<>();
        int sequence = 1;
        for (Element element : diagram.elements()) {
            PlacedElement item = place(tables, element, NativeUml.node(kind, element.kind()), location,
                    sequence++, bounds.get(element.id()), 0);
            writeClassMembers(tables, item.objectId(), element);
            placed.put(element.id(), item);
        }
        return placed;
    }

    private static Map<String, PlacedElement> placeStructuralElements(Tables tables, Diagram diagram,
            DiagramKind kind, DiagramLocation location) throws IOException {
        Map<String, PlacedElement> placed = new HashMap<>();
        int top = DIAGRAM_TOP;
        int rowHeight = 0;
        for (int i = 0; i < diagram.elements().size(); i++) {
            int column = i % 3;
            if (i > 0 && column == 0) {
                top += rowHeight + 70;
                rowHeight = 0;
            }
            Element element = diagram.elements().get(i);
            int height = 70 + 18 * element.memberCount();
            rowHeight = Math.max(rowHeight, height);
            int left = 60 + column * 320;
            Bounds bounds = "StateNode".equals(NativeUml.node(kind, element.kind()).name())
                    ? new Bounds(left + 105, top + 25, 24, 24) : new Bounds(left, top, 230, height);
            PlacedElement item = place(tables, element, NativeUml.node(kind, element.kind()), location, i + 1, bounds, 0);
            placed.put(element.id(), item);
        }
        return placed;
    }

    private static Map<String, PlacedElement> placeSequence(Tables tables, Diagram diagram, DiagramLocation location)
            throws IOException {
        Map<String, PlacedElement> placed = new HashMap<>();
        int height = Math.max(240, 145 + 45 * diagram.relationships().size());
        for (int i = 0; i < diagram.elements().size(); i++) {
            Element element = diagram.elements().get(i);
            placed.put(element.id(), place(tables, element, NativeUml.node(DiagramKind.SEQUENCE_DIAGRAM, element.kind()),
                    location, i + 1, new Bounds(64 + i * 205, 50, 135, height), 0));
        }
        return placed;
    }

    private static Map<String, PlacedElement> placeActivity(Tables tables, Diagram diagram, DiagramLocation location)
            throws IOException {
        Map<String, PlacedElement> placed = new HashMap<>();
        Map<String, Integer> laneOffsets = new HashMap<>();
        Map<String, Integer> rows = new HashMap<>();
        int sequence = 1;
        int left = 45;
        for (Element element : diagram.elements()) {
            if (!"partition".equals(element.kind())) continue;
            int count = (int) diagram.elements().stream().filter(node -> element.id().equals(node.lane())).count();
            int height = 80 + 104 * Math.max(1, count);
            PlacedElement lane = place(tables, element, NativeUml.node(DiagramKind.ACTIVITY_DIAGRAM, "partition"),
                    location, sequence++, new Bounds(left, 30, 262, height), 0);
            placed.put(element.id(), lane);
            laneOffsets.put(element.id(), left);
            left += 282;
        }
        for (Element element : diagram.elements()) {
            if ("partition".equals(element.kind())) continue;
            int offset = laneOffsets.getOrDefault(element.lane(), left);
            int row = rows.merge(element.lane(), 1, Integer::sum) - 1;
            int top = 75 + row * 104;
            var type = NativeUml.node(DiagramKind.ACTIVITY_DIAGRAM, element.kind());
            Bounds bounds = switch (type.name()) {
                case "StateNode" -> new Bounds(offset + 119, top + 18, 24, 24);
                case "Synchronization" -> new Bounds(offset + 71, top + 22, 120, 8);
                case "Decision", "MergeNode" -> new Bounds(offset + 104, top + 10, 54, 48);
                default -> new Bounds(offset + 48, top, 166, 62);
            };
            int parent = element.lane() == null ? 0 : placed.get(element.lane()).objectId();
            placed.put(element.id(), place(tables, element, type, location, sequence++, bounds, parent));
        }
        return placed;
    }
    private static void writeClassMembers(Tables tables, int objectId, Element element) throws IOException {
        if (element.attributes() != null) {
            for (int i = 0; i < element.attributes().size(); i++) {
                Attribute attribute = element.attributes().get(i);
                tables.append("t_attribute", fields("Object_ID", objectId, "Name", attribute.name(),
                        "Type", attribute.type(), "Scope", "Private", "LowerBound", "1", "UpperBound", "1",
                        "Pos", i, "ea_guid", guid()));
            }
        }
        if (element.operations() != null) {
            for (int i = 0; i < element.operations().size(); i++) {
                Operation operation = element.operations().get(i);
                int operationId = tables.insert("t_operation", "OperationID", fields("Object_ID", objectId,
                        "Name", operation.name(), "Type", operation.type(), "Scope", "Public",
                        "Concurrency", "Sequential", "Pos", i, "ea_guid", guid()));
                if (operation.parameters() == null) continue;
                for (int j = 0; j < operation.parameters().size(); j++) {
                    Parameter parameter = operation.parameters().get(j);
                    tables.append("t_operationparams", fields("OperationID", operationId, "Name", parameter.name(),
                            "Type", parameter.type(), "Kind", "in", "Pos", j, "ea_guid", guid()));
                }
            }
        }
    }

    private static PlacedElement place(Tables tables, Element element, NativeUml.NodeType type,
                    DiagramLocation location, int sequence, Bounds bounds, int parent) throws IOException {
        Map<String, Object> row = objectFields(type.name(), element.name(), location.packageId(),
                elementGuid(location.guid(), element.id()), location.now(), sequence);
        row.put("Note", element.notes());
        row.put("NType", type.subtype());
        row.put("ParentID", parent);
        if ("State".equals(type.name())) {
            row.put("PDATA1", "0");
            row.put("PDATA2", "0");
        }
        int objectId = tables.insert("t_object", "Object_ID", row);
        String diagramUid = String.format(Locale.ROOT, "%08X", sequence);
        String style = (type.name().equals("ActivityPartition") ? "Dockable=on;" : "") + "DUID=" + diagramUid + ";";
        tables.append("t_diagramobjects", fields(
                "Diagram_ID", location.id(), "Object_ID", objectId, "Sequence", sequence,
                "RectTop", -bounds.y(), "RectLeft", bounds.x(), "RectRight", bounds.right(),
                "RectBottom", -bounds.bottom(), "ObjectStyle", style));
        return new PlacedElement(objectId, diagramUid, bounds.x() + bounds.width() / 2);
    }

    static String elementGuid(String diagramGuid, String id) {
        UUID value = UUID.nameUUIDFromBytes((diagramGuid.toUpperCase(Locale.ROOT) + ":" + id)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return "{" + value.toString().toUpperCase(Locale.ROOT) + "}";
    }
    private static Map<String, Object> objectFields(String type, String name, int packageId, String guid,
                                                     LocalDateTime now, int position) {
        return fields("Object_Type", type, "Name", name, "Package_ID", packageId, "ea_guid", guid,
                "CreatedDate", now, "ModifiedDate", now, "TPos", position, "Diagram_ID", 0, "ParentID", 0,
                "Version", "1.0", "Phase", "1.0", "Status", "Proposed", "Scope", "Public",
                "NType", 0, "Classifier", 0, "Abstract", "0", "Complexity", "1", "GenType", "<none>",
                "Backcolor", -1, "Bordercolor", -1, "BorderWidth", -1, "BorderStyle", 0, "Fontcolor", -1);
    }

    private static void connect(Tables tables, int diagramId, Relationship link, PlacedElement source,
                                PlacedElement target, int sequence, int lineStyle) throws IOException {
        boolean association = link.type().equals("association") || link.type().equals("communicationPath");
        boolean useCaseRelation = link.type().equals("include") || link.type().equals("extend");
        String type = NativeUml.connector(link.type());
        Map<String, Object> connector = fields(
                "Connector_Type", type,
                "Direction", association ? "Unspecified" : "Source -> Destination",
                "Start_Object_ID", source.objectId(), "End_Object_ID", target.objectId(),
                "SubType", useCaseRelation ? link.type().equals("include") ? "Includes" : "Extends" : null,
                "Stereotype", useCaseRelation ? link.type() : null,
                "Btm_Mid_Label", useCaseRelation ? "«" + link.type() + "»" : null,
                "SourceAccess", "Public", "DestAccess", "Public",
                "SourceContainment", "Unspecified", "DestContainment", "Unspecified",
                "SourceIsNavigable", false, "DestIsNavigable", !association,
                "RouteStyle", 3, "LineColor", -1, "DiagramID", 0, "ea_guid", guid());
        if (link.name() != null) {
            connector.put("Name", link.name());
            connector.put("Top_Mid_Label", link.name());
        }
        if (link.sourceMultiplicity() != null) {
            connector.put("SourceCard", link.sourceMultiplicity());
            connector.put("Btm_Start_Label", link.sourceMultiplicity());
        }
        if (link.targetMultiplicity() != null) {
            connector.put("DestCard", link.targetMultiplicity());
            connector.put("Btm_End_Label", link.targetMultiplicity());
        }
        NativeUml.connectorDetails(connector, link, diagramId, sequence, source.centerX(), target.centerX());
        int connectorId = tables.insert("t_connector", "Connector_ID", connector);
        // EA stores sequence-message placement on the connector itself.
        if (NativeUml.sequenceMessage(link.type())) return;
        tables.append("t_diagramlinks", fields(
                "DiagramID", diagramId, "ConnectorID", connectorId, "Hidden", false,
                "Geometry", "EDGE=" + (useCaseRelation ? 1 : 2) + ";$LLB=;LLT=;LMT=;LMB=;LRT=;LRB=;",
                "Style", "Mode=" + lineStyle + ";EOID=" + target.diagramUid() + ";SOID=" + source.diagramUid() + ";"));
    }

    private static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            row.put((String) pairs[i], pairs[i + 1]);
        }
        return row;
    }

    static String guid() {
        return "{" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT) + "}";
    }
}

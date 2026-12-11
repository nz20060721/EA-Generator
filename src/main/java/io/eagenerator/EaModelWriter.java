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

final class EaModelWriter {
    interface Tables {
        int updateRoot(String name, LocalDateTime now) throws IOException;

        int insert(String table, String idColumn, Map<String, Object> values) throws IOException;

        default void append(String table, Map<String, Object> values) throws IOException {
            insert(table, null, values);
        }
    }

    private record PlacedElement(int objectId, String diagramUid) {}

    private static final int DIAGRAM_TOP = 70;
    private static final int ROW_SPACING = 142;

    private record PackagePosition(int id, int diagrams) {}

    static void write(Tables tables, UmlModel model) throws IOException {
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
            writeDiagram(tables, diagram, next, now);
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

    private static void writeDiagram(Tables tables, Diagram diagram, PackagePosition location, LocalDateTime now)
            throws IOException {
        DiagramKind kind = DiagramKind.fromId(diagram.kind());
        boolean useCase = kind == DiagramKind.USE_CASE_DIAGRAM;
        String data = "HideRel=0;ShowSN=0;ShowIcons=1;";
        String style = "TConnectorNotation=UML 2.1;TExplicitNavigability=0;";
        if (kind == DiagramKind.CLASS_DIAGRAM) {
            data += "OpParams=1;HideAtts=0;HideOps=0;";
            style += "ShowOpRetType=1;";
        }
        int diagramId = tables.insert("t_diagram", "Diagram_ID", fields(
                "ParentID", 0, "Package_ID", location.id(), "Diagram_Type", kind.eaType, "Name", diagram.diagram(),
                "ea_guid", guid(), "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", location.diagrams(),
                "Orientation", useCase ? "P" : "L", "Scale", 100, "cx", useCase ? 780 : 1120,
                "cy", useCase ? 1138 : 794, "ShowDetails", 0,
                "AttPub", true, "AttPri", true, "AttPro", true, "ShowPackageContents", true,
                "PDATA", data, "StyleEx", style));
        Map<String, PlacedElement> placed = useCase
                ? placeUseCases(tables, diagram, location.id(), diagramId, now)
                : placeStructuralElements(tables, diagram, location.id(), diagramId, now);
        for (Relationship link : diagram.relationships()) {
            connect(tables, diagramId, link, placed.get(link.from()), placed.get(link.to()));
        }
    }

    private static Map<String, PlacedElement> placeUseCases(Tables tables, Diagram model, int packageId,
                                                          int diagramId, LocalDateTime now) throws IOException {
        List<Element> actors = model.elements().stream().filter(element -> ACTOR.equals(element.kind())).toList();
        List<Element> useCases = model.elements().stream().filter(element -> USE_CASE.equals(element.kind())).toList();
        Map<String, PlacedElement> placed = new HashMap<>();
        int rows = Math.max(actors.size(), useCases.size());
        int actorSpacing = actors.size() == 1 ? 0 : Math.multiplyExact(rows - 1, ROW_SPACING) / (actors.size() - 1);
        int actorTop = DIAGRAM_TOP + (actors.size() == 1 ? (rows - 1) * ROW_SPACING / 2 : 0);
        int sequence = 1;
        for (Element element : actors) {
            int top = actorTop + (sequence - 1) * actorSpacing;
            placed.put(element.id(), place(tables, element, "Actor", packageId,
                    diagramId, now, sequence++, 80, top, 78, 90));
        }
        int columnTop = DIAGRAM_TOP;
        for (Element element : useCases) {
            placed.put(element.id(), place(tables, element, "UseCase", packageId,
                    diagramId, now, sequence++, 350, columnTop, 230, 76));
            columnTop += ROW_SPACING;
        }
        return placed;
    }

    private static Map<String, PlacedElement> placeStructuralElements(Tables tables, Diagram diagram, int packageId,
                                                                     int diagramId, LocalDateTime now) throws IOException {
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
            String type = switch (element.kind()) {
                case CLASS -> "Class";
                case COMPONENT -> "Component";
                case INTERFACE -> "Interface";
                default -> throw new IllegalArgumentException("Unexpected structural element: " + element.kind());
            };
            int height = 70 + 18 * element.memberCount();
            rowHeight = Math.max(rowHeight, height);
            PlacedElement item = place(tables, element, type, packageId, diagramId, now,
                    i + 1, 60 + column * 320, top, 230, height);
            writeClassMembers(tables, item.objectId(), element);
            placed.put(element.id(), item);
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

    private static PlacedElement place(Tables tables, Element element, String type, int packageId, int diagramId,
                                       LocalDateTime now, int sequence, int left, int top, int width, int height)
            throws IOException {
        Map<String, Object> row = objectFields(type, element.name(), packageId, guid(), now, sequence);
        row.put("Note", element.notes());
        int objectId = tables.insert("t_object", "Object_ID", row);
        // DUID identifies this placement in the diagram's connector styles.
        String diagramUid = String.format(Locale.ROOT, "%08X", sequence);
        tables.append("t_diagramobjects", fields(
                "Diagram_ID", diagramId, "Object_ID", objectId, "Sequence", sequence,
                "RectTop", -top, "RectLeft", left, "RectRight", left + width, "RectBottom", -(top + height),
                "ObjectStyle", "DUID=" + diagramUid + ";"));
        return new PlacedElement(objectId, diagramUid);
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
                                PlacedElement target) throws IOException {
        boolean association = link.type().equals("association");
        boolean useCaseRelation = link.type().equals("include") || link.type().equals("extend");
        String type = switch (link.type()) {
            case "association" -> "Association";
            case "include", "extend" -> "UseCase";
            case "dependency" -> "Dependency";
            case "realization" -> "Realisation";
            default -> throw new IllegalArgumentException("Unexpected relationship: " + link.type());
        };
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
        int connectorId = tables.insert("t_connector", "Connector_ID", connector);
        tables.append("t_diagramlinks", fields(
                "DiagramID", diagramId, "ConnectorID", connectorId, "Hidden", false,
                "Geometry", "EDGE=" + (useCaseRelation ? 1 : 2) + ";$LLB=;LLT=;LMT=;LMB=;LRT=;LRB=;",
                "Style", "Mode=3;EOID=" + target.diagramUid() + ";SOID=" + source.diagramUid() + ";"));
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

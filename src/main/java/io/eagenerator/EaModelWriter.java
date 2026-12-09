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

import static io.eagenerator.UseCaseModel.*;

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

    static void write(Tables tables, UseCaseModel model) throws IOException {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        int rootId = tables.updateRoot(model.model(), now);
        String packageGuid = guid();
        int packageId = tables.insert("t_package", "Package_ID", fields(
                "Name", model.packageName(), "Parent_ID", rootId, "ea_guid", packageGuid,
                "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", 1,
                "PackageFlags", "isModel=1;VICON=1;", "BatchSave", 0, "BatchLoad", 0));
        Map<String, Object> packageObject = objectFields("Package", model.packageName(), rootId, packageGuid, now, 1);
        packageObject.put("PDATA1", Integer.toString(packageId));
        tables.insert("t_object", "Object_ID", packageObject);

        int diagramId = tables.insert("t_diagram", "Diagram_ID", fields(
                "ParentID", 0, "Package_ID", packageId, "Diagram_Type", "Use Case", "Name", model.diagram(),
                "ea_guid", guid(), "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", 1,
                "Orientation", "P", "Scale", 100, "cx", 780, "cy", 1138, "ShowDetails", 0,
                "AttPub", true, "AttPri", true, "AttPro", true, "ShowPackageContents", true,
                "PDATA", "HideRel=0;ShowSN=0;ShowIcons=1;",
                "StyleEx", "TConnectorNotation=UML 2.1;TExplicitNavigability=0;"));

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
        for (Relationship link : model.relationships()) {
            connect(tables, diagramId, link, placed.get(link.from()), placed.get(link.to()));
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
        int connectorId = tables.insert("t_connector", "Connector_ID", fields(
                "Connector_Type", association ? "Association" : "UseCase",
                "Direction", association ? "Unspecified" : "Source -> Destination",
                "Start_Object_ID", source.objectId(), "End_Object_ID", target.objectId(),
                "SubType", association ? null : link.type().equals("include") ? "Includes" : "Extends",
                "Stereotype", association ? null : link.type(),
                "Btm_Mid_Label", association ? null : "«" + link.type() + "»",
                "SourceAccess", "Public", "DestAccess", "Public",
                "SourceContainment", "Unspecified", "DestContainment", "Unspecified",
                "SourceIsNavigable", false, "DestIsNavigable", !association,
                "RouteStyle", 3, "LineColor", -1, "DiagramID", 0, "ea_guid", guid()));
        tables.append("t_diagramlinks", fields(
                "DiagramID", diagramId, "ConnectorID", connectorId, "Hidden", false,
                "Geometry", "EDGE=" + (association ? 2 : 1) + ";$LLB=;LLT=;LMT=;LMB=;LRT=;LRB=;",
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

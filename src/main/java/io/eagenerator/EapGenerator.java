package io.eagenerator;

import com.healthmarketscience.jackcess.Column;
import com.healthmarketscience.jackcess.Database;
import com.healthmarketscience.jackcess.DatabaseBuilder;
import com.healthmarketscience.jackcess.Row;
import com.healthmarketscience.jackcess.Table;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class EapGenerator {
    private static final List<String> MODEL_TABLES = List.of(
            "t_package", "t_object", "t_connector", "t_diagram", "t_diagramobjects", "t_diagramlinks");
    private static final Set<Database.FileFormat> JET4 = Set.of(
            Database.FileFormat.V2000, Database.FileFormat.V2003, Database.FileFormat.GENERIC_JET4);
    private static final int DIAGRAM_TOP = 70;
    private static final int ROW_SPACING = 142;

    private record PlacedElement(int objectId, String diagramUid) {}

    static void inspect(Path file) throws IOException {
        try (Database db = database(file).setReadOnly(true).open()) {
            System.out.printf("Format: %s | tables: %d%n", db.getFileFormat(), db.getTableNames().size());
            for (String name : MODEL_TABLES) {
                Table table = db.getTable(name);
                String count = table == null ? "missing" : Integer.toString(table.getRowCount());
                System.out.printf("%s: %s%n", name, count);
            }
        }
    }

    static void generate(UseCaseModel model, Path template, Path output) throws IOException {
        Path destination = output.toAbsolutePath().normalize();
        if (destination.getFileName() == null || !destination.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".eap")) {
            throw new IllegalArgumentException("The output filename must end in .eap.");
        }
        if (Files.exists(destination)) {
            throw new IllegalArgumentException("The output already exists: " + destination);
        }
        if (!Files.isDirectory(destination.getParent())) {
            throw new IllegalArgumentException("The output directory does not exist: " + destination.getParent());
        }

        // Publish only a complete repository. The template is opened for reading.
        Path temporary = Files.createTempFile(destination.getParent(), ".ea-generator-", ".eap");
        try {
            try (InputStream input = Files.newInputStream(template)) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.READ, StandardOpenOption.WRITE);
                 Database db = database(temporary).setChannel(channel).open()) {
                if (!JET4.contains(db.getFileFormat())) {
                    throw new IllegalArgumentException("A writable Jet 4.0 EABase is required. Found: " + db.getFileFormat());
                }
                writeModel(db, model);
            }
            Files.move(temporary, destination);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static DatabaseBuilder database(Path file) {
        return new DatabaseBuilder(file).setIgnoreBrokenSystemCatalogIndex(true);
    }

    private static void writeModel(Database db, UseCaseModel model) throws IOException {
        Map<String, Table> tables = new HashMap<>();
        for (String name : MODEL_TABLES) {
            Table table = db.getTable(name);
            if (table == null) {
                throw new IllegalArgumentException("EA template table is missing: " + name);
            }
            int expectedRows = name.equals("t_package") ? 1 : 0;
            if (table.getRowCount() != expectedRows) {
                throw new IllegalArgumentException("Use a blank EABase template. Unexpected rows in " + name);
            }
            tables.put(name, table);
        }

        Table packages = tables.get("t_package");
        Row root = packages.iterator().next();
        Integer rootId = root.getInt("Package_ID");
        if (rootId == null || rootId <= 0 || !Integer.valueOf(0).equals(root.getInt("Parent_ID"))) {
            throw new IllegalArgumentException("The EA template must have one root model package.");
        }
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        root.put("Name", model.model());
        root.put("ModifiedDate", now);
        packages.updateRow(root);

        String packageGuid = guid();
        int packageId = insert(packages, "Package_ID", fields(
                "Name", model.packageName(), "Parent_ID", rootId, "ea_guid", packageGuid,
                "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", 1,
                "PackageFlags", "isModel=1;VICON=1;", "BatchSave", 0, "BatchLoad", 0));
        Table objects = tables.get("t_object");
        Map<String, Object> packageObject = objectFields("Package", model.packageName(), rootId, packageGuid, now, 1);
        packageObject.put("PDATA1", Integer.toString(packageId));
        insert(objects, "Object_ID", packageObject);

        int diagramId = insert(tables.get("t_diagram"), "Diagram_ID", fields(
                "ParentID", 0, "Package_ID", packageId, "Diagram_Type", "Use Case", "Name", model.diagram(),
                "ea_guid", guid(), "CreatedDate", now, "ModifiedDate", now, "Version", "1.0", "TPos", 1,
                "Orientation", "P", "Scale", 100, "cx", 780, "cy", 1138, "ShowDetails", 0,
                "AttPub", true, "AttPri", true, "AttPro", true, "ShowPackageContents", true,
                "PDATA", "HideRel=0;ShowSN=0;ShowIcons=1;",
                "StyleEx", "TConnectorNotation=UML 2.1;TExplicitNavigability=0;"));

        Map<String, PlacedElement> placed = new HashMap<>();
        Table diagramObjects = tables.get("t_diagramobjects");
        int rows = Math.max(model.actors().size(), model.useCases().size());
        int actorSpacing = model.actors().size() == 1 ? 0
                : Math.multiplyExact(rows - 1, ROW_SPACING) / (model.actors().size() - 1);
        int actorTop = DIAGRAM_TOP + (model.actors().size() == 1 ? (rows - 1) * ROW_SPACING / 2 : 0);
        int sequence = 1;
        for (UseCaseModel.Element element : model.actors()) {
            int top = actorTop + (sequence - 1) * actorSpacing;
            placed.put(element.id(), place(objects, diagramObjects, element, "Actor", packageId,
                    diagramId, now, sequence++, 80, top, 78, 90));
        }
        int columnTop = DIAGRAM_TOP;
        for (UseCaseModel.Element element : model.useCases()) {
            placed.put(element.id(), place(objects, diagramObjects, element, "UseCase", packageId,
                    diagramId, now, sequence++, 350, columnTop, 230, 76));
            columnTop += ROW_SPACING;
        }

        for (UseCaseModel.Relationship link : model.relationships()) {
            connect(tables.get("t_connector"), tables.get("t_diagramlinks"), diagramId, link,
                    placed.get(link.from()), placed.get(link.to()));
        }
    }

    private static PlacedElement place(Table objects, Table diagramObjects, UseCaseModel.Element element,
                                         String type, int packageId, int diagramId, LocalDateTime now,
                                         int sequence, int left, int top, int width, int height) throws IOException {
        Map<String, Object> row = objectFields(type, element.name(), packageId, guid(), now, sequence);
        row.put("Note", element.notes());
        int objectId = insert(objects, "Object_ID", row);
        // DUID identifies this placement in the diagram's connector styles.
        String diagramUid = String.format(Locale.ROOT, "%08X", sequence);
        diagramObjects.addRowFromMap(fields(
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

    private static void connect(Table connectors, Table diagramLinks, int diagramId, UseCaseModel.Relationship link,
                                PlacedElement source, PlacedElement target) throws IOException {
        boolean association = link.type().equals("association");
        int connectorId = insert(connectors, "Connector_ID", fields(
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
        diagramLinks.addRowFromMap(fields(
                "DiagramID", diagramId, "ConnectorID", connectorId, "Hidden", false,
                "Geometry", "EDGE=" + (association ? 2 : 1) + ";$LLB=;LLT=;LMT=;LMB=;LRT=;LRB=;",
                "Style", "Mode=3;EOID=" + target.diagramUid() + ";SOID=" + source.diagramUid() + ";"));
    }

    private static int insert(Table table, String idColumn, Map<String, Object> fields) throws IOException {
        Column id = table.getColumn(idColumn);
        if (!id.isAutoNumber()) {
            throw new IllegalArgumentException("Expected an AutoNumber column: " + table.getName() + "." + idColumn);
        }
        return ((Number) table.addRowFromMap(fields).get(idColumn)).intValue();
    }

    private static Map<String, Object> fields(Object... pairs) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            row.put((String) pairs[i], pairs[i + 1]);
        }
        return row;
    }

    private static String guid() {
        return "{" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT) + "}";
    }
}

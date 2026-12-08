package io.eagenerator;

import java.io.IOException;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) {
        try {
            if (args.length == 2 && args[0].equals("inspect")) {
                EapGenerator.inspect(Path.of(args[1]));
            } else if (args.length == 4 && args[0].equals("generate")) {
                Path output = Path.of(args[3]);
                EapGenerator.generate(UseCaseModel.read(Path.of(args[1])), Path.of(args[2]), output);
                System.out.println("Created " + output.toAbsolutePath().normalize());
            } else if (args.length == 1 && (args[0].equals("--help") || args[0].equals("-h"))) {
                usage();
            } else {
                usage();
                System.exit(2);
            }
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void usage() {
        System.out.println("java -jar ea-generator.jar generate MODEL.json EABase.eap[x] OUTPUT.eap");
        System.out.println("java -jar ea-generator.jar inspect PROJECT.eap[x]");
    }
}

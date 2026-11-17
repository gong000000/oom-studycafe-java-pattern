package cse.oom.team14.common;

import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class LegacyDataFiles {
    private LegacyDataFiles() { }

    static void write(Path directory, String fileName, Object value) throws IOException {
        Files.createDirectories(directory);
        try (ObjectOutputStream out = new ObjectOutputStream(
                Files.newOutputStream(directory.resolve(fileName)))) {
            out.writeObject(value);
        }
    }
}

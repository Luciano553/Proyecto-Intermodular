package org.server.Util;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class LogManager {

    private static final Path LOG_DIR = Paths.get("logs");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static synchronized void log(String sessionId, String message) {
        try {
            if (!Files.exists(LOG_DIR))
                Files.createDirectories(LOG_DIR);
            Path file = LOG_DIR.resolve(sessionId + ".log");
            try (BufferedWriter w = Files.newBufferedWriter(
                    file,
                    java.nio.charset.StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND)) {
                String time = LocalDateTime.now().format(TIME);
                w.write("[" + time + "] " + message);
                w.newLine();
            }
        } catch (IOException e) {
            System.err.println(e.getMessage());
        }
    }
}

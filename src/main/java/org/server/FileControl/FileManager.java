package org.server.FileControl;

import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.json.JSONArray;
import org.json.JSONObject;

public class FileManager {

    private final String BASE_PATH = "upload";

    public void generateJson(HttpExchange exchange, String user, String folder) throws IOException {
        Path dir = Paths.get(BASE_PATH, user, folder);
        if (!Files.exists(dir)) Files.createDirectories(dir);

        JSONArray arr = new JSONArray();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path p : stream) {
                JSONObject obj = new JSONObject();
                obj.put("name", p.getFileName().toString());
                obj.put("type", Files.isDirectory(p) ? "folder" : "file");
                if (!Files.isDirectory(p)) {
                    obj.put("size", Files.size(p));
                    obj.put("lastModified", Files.getLastModifiedTime(p).toString());
                }
                arr.put(obj);
            }
        }

        byte[] data = arr.toString().getBytes();
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, data.length);
        exchange.getResponseBody().write(data);
        exchange.close();
    }

    public void fileupload(HttpExchange exchange, String user, String folder) throws IOException {
        Path destDir = Paths.get(BASE_PATH, user, folder);
        Files.createDirectories(destDir);

        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.contains("multipart/form-data")) {
            exchange.sendResponseHeaders(400, -1);
            exchange.close();
            return;
        }

        // Obtener boundary
        String boundary = "--" + contentType.split("boundary=")[1];

        InputStream in = exchange.getRequestBody();
        BufferedInputStream input = new BufferedInputStream(in);

        byte[] buffer = new byte[8192];
        ByteArrayOutputStream headerBuffer = new ByteArrayOutputStream();

        OutputStream fileOut = null;
        String fileName = null;
        boolean writingFile = false;

        int read;
        byte[] prev = new byte[0];

        while ((read = input.read(buffer)) != -1) {
            byte[] combined = new byte[prev.length + read];
            System.arraycopy(prev, 0, combined, 0, prev.length);
            System.arraycopy(buffer, 0, combined, prev.length, read);

            int pos = 0;
            while (true) {
                int boundaryIndex = indexOf(combined, boundary.getBytes(), pos);
                if (boundaryIndex == -1) break;

                if (writingFile && fileOut != null) {
                    fileOut.write(combined, pos, boundaryIndex - pos - 2); // -2 para quitar CRLF antes del boundary
                    fileOut.close();
                    fileOut = null;
                    writingFile = false;
                }

                // Leer headers
                int headerStart = boundaryIndex + boundary.length() + 2; // CRLF
                int headerEnd = indexOf(combined, "\r\n\r\n".getBytes(), headerStart);
                if (headerEnd == -1) break; // aún no tenemos todos los headers

                String headers = new String(combined, headerStart, headerEnd - headerStart, java.nio.charset.StandardCharsets.ISO_8859_1);
                if (headers.contains("filename=\"")) {
                    int s = headers.indexOf("filename=\"") + 10;
                    int e = headers.indexOf("\"", s);
                    fileName = headers.substring(s, e);
                    Path filePath = destDir.resolve(fileName);
                    fileOut = Files.newOutputStream(filePath);
                    writingFile = true;
                }
                pos = headerEnd + 4; // saltar CRLF
            }

            if (writingFile && fileOut != null) {
                // Guardar últimos bytes que no son boundary
                int safeLength = combined.length - boundary.length() - 4;
                if (safeLength > 0) fileOut.write(combined, 0, safeLength);
            }

            prev = Arrays.copyOfRange(combined, Math.max(0, combined.length - boundary.length() - 4), combined.length);
        }

        if (fileOut != null) fileOut.close();
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }

    private int indexOf(byte[] data, byte[] pattern, int start) {
        for (int i = start; i <= data.length - pattern.length; i++) {
            boolean found = true;
            for (int j = 0; j < pattern.length; j++) {
                if (data[i + j] != pattern[j]) {
                    found = false;
                    break;
                }
            }
            if (found) return i;
        }
        return -1;
    }

    public void createFolder(HttpExchange exchange, String user, String folder, String newName) throws IOException {
        Path newDir = Paths.get(BASE_PATH, user, folder, newName);
        Files.createDirectories(newDir);
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }

    public void deleteFile(HttpExchange exchange, String user, String folder, String name) throws IOException {
        Path path = Paths.get(BASE_PATH, user, folder, name);
        if (Files.exists(path)) {
            if (Files.isDirectory(path)) {
                Files.walk(path).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            } else {
                Files.delete(path);
            }
        }
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }

    public void renameFile(HttpExchange exchange, String user, String folder, String oldName, String newName) throws IOException {
        Path src = Paths.get(BASE_PATH, user, folder, oldName);
        Path dest = Paths.get(BASE_PATH, user, folder, newName);
        Files.move(src, dest, StandardCopyOption.REPLACE_EXISTING);
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }

    public void downloadFile(HttpExchange exchange, String user, String folder, String fileName) throws IOException {
        Path path = Paths.get(BASE_PATH, user, folder, fileName);
        if (!Files.exists(path)) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }

        if (Files.isDirectory(path)) {
            // Comprimir carpeta como ZIP
            Path zipPath = Files.createTempFile("folder-", ".zip");
            try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(zipPath))) {
                Files.walk(path).filter(p -> !Files.isDirectory(p)).forEach(p -> {
                    ZipEntry entry = new ZipEntry(path.relativize(p).toString());
                    try {
                        zos.putNextEntry(entry);
                        Files.copy(p, zos);
                        zos.closeEntry();
                    } catch (IOException e) { e.printStackTrace(); }
                });
            }
            byte[] zipBytes = Files.readAllBytes(zipPath);
            exchange.getResponseHeaders().add("Content-Type", "application/zip");
            exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"" + fileName + ".zip\"");
            exchange.sendResponseHeaders(200, zipBytes.length);
            exchange.getResponseBody().write(zipBytes);
            Files.delete(zipPath);
        } else {
            exchange.getResponseHeaders().add("Content-Type", "application/octet-stream");
            exchange.getResponseHeaders().add("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
            try (InputStream in = Files.newInputStream(path);
                 OutputStream out = exchange.getResponseBody()) {
                exchange.sendResponseHeaders(200, Files.size(path));
                in.transferTo(out);
            }
        }
        exchange.close();
    }
}

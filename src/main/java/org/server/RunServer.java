package org.server;

import com.sun.net.httpserver.*;
import org.server.DBconn.DataBaseManager;
import org.server.FileControl.FileManager;
import org.server.Util.LogManager;
import javax.net.ssl.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.File;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyStore;

import static org.server.Util.Cookies.*;

public class RunServer {
    private final DataBaseManager dataBaseManager;
    private final FileManager fileManager;
    private HttpsServer server;

    public RunServer(DataBaseManager dataBaseManager) {
        this.dataBaseManager = dataBaseManager;
        this.fileManager = new FileManager();
        try {
            Run();
        } catch (IOException e) {
            System.err.println("Error al iniciar servidor: " + e.getMessage());
        }
    }

    // Logs
    private void logRequest(HttpExchange exchange) {
        String session = getSessionId(exchange);
        String user = (session != null) ? dataBaseManager.searchSession(session) : "NO_SESSION";
        String ip = exchange.getRemoteAddress().toString();
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().toString();

        LogManager.log(session != null ? session : "NO_SESSION",
                "Request " + method + " " + path + " | User=" + user + " | IP=" + ip);
    }

    // HTTPS Server
    private void Run() throws IOException {
        try {
            // Cargar el keystore
            char[] pass = "PiDrive".toCharArray();
            KeyStore ks = KeyStore.getInstance("JKS");
            ks.load(new FileInputStream("cert/server.jks"), pass);

            // KeyManager
            KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
            kmf.init(ks, pass);

            // SSLContext
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(kmf.getKeyManagers(), null, null);

            // Crear servidor HTTPS
            this.server = HttpsServer.create(new InetSocketAddress("0.0.0.0", 8443), 25);

            // Configuración HTTPS
            server.setHttpsConfigurator(new HttpsConfigurator(sslContext) {
                public void configure(HttpsParameters params) {
                    try {
                        SSLContext c = getSSLContext();
                        SSLEngine engine = c.createSSLEngine();

                        params.setNeedClientAuth(false);
                        params.setCipherSuites(engine.getEnabledCipherSuites());
                        params.setProtocols(engine.getEnabledProtocols());

                        SSLParameters defaultParams = c.getDefaultSSLParameters();
                        params.setSSLParameters(defaultParams);
                    } catch (Exception ex) {
                        System.err.println("Error configurando HTTPS: " + ex.getMessage());
                    }
                }
            });

        } catch (Exception e) {
            System.err.println("Error creando servidor HTTPS: " + e.getMessage());
            return;
        }

        // Contexto principal
        server.createContext("/", exchange -> {
            logRequest(exchange);
            String method = exchange.getRequestMethod();

            if (method.equalsIgnoreCase("GET")) {
                String cookie = getSessionId(exchange);
                String user = (cookie != null) ? dataBaseManager.searchSession(cookie) : "";
                boolean logueado = dataBaseManager.getUser(user).equals("Usuario Encontrado correctamente");

                if (logueado) {
                    exchange.getResponseHeaders().add("Location", "/home");
                } else {
                    exchange.getResponseHeaders().add("Location", "/login");
                }
                exchange.sendResponseHeaders(302, -1);
                exchange.close();
            }
        });

        login();
        home();
        errorlogin();

        server.setExecutor(java.util.concurrent.Executors.newCachedThreadPool());
        server.start();

        System.out.println("Servidor HTTPS iniciado en:");
        System.out.println(" → https://127.0.0.1:8443/");
    }

    // Login
    private void login() {
        server.createContext("/login", exchange -> {
            logRequest(exchange);
            String method = exchange.getRequestMethod();
            String cookiee = getSessionId(exchange);
            String user = (cookiee != null) ? dataBaseManager.searchSession(cookiee) : "";

            if (dataBaseManager.getUser(user).equals("Usuario Encontrado correctamente")) {
                exchange.getResponseHeaders().add("Location", "/home");
                exchange.sendResponseHeaders(302, -1);
                exchange.close();
                return;
            }

            if (method.equalsIgnoreCase("POST")) {
                InputStream is = exchange.getRequestBody();
                String body = new String(is.readAllBytes());
                is.close();

                String[] params = body.split("&");
                String username = params[0].split("=")[1];
                String password = params[1].split("=")[1];

                if (dataBaseManager.searchUser(username, password)) {
                    generateCookie(exchange, username, dataBaseManager);
                    exchange.getResponseHeaders().add("Location", "/home");
                } else {
                    exchange.getResponseHeaders().add("Location", "/error_login");
                }

                exchange.sendResponseHeaders(302, -1);
                exchange.close();
                return;
            }

            // GET
            String html = Files.readString(Paths.get("frontend/login.html"));
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, html.getBytes().length);
            exchange.getResponseBody().write(html.getBytes());
            exchange.close();
        });
    }

    // Home
    private void home() {
        server.createContext("/home", exchange -> {
            logRequest(exchange);
            String cookie = getSessionId(exchange);
            String user = (cookie != null) ? dataBaseManager.searchSession(cookie) : "";

            if (!dataBaseManager.getUser(user).equals("Usuario Encontrado correctamente")) {
                exchange.getResponseHeaders().add("Location", "/login");
                exchange.sendResponseHeaders(302, -1);
                exchange.close();
                return;
            }

            String html = Files.readString(Paths.get("frontend/home.html"));
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, html.getBytes().length);
            exchange.getResponseBody().write(html.getBytes());
            exchange.close();
        });

        // API
        server.createContext("/api", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            fileManager.generateJson(exchange, user, folder != null ? folder : "");
        });

        // Upload
        server.createContext("/upload", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            fileManager.fileupload(exchange, user, folder != null ? folder : "");
        });

        // Crear carpeta
        server.createContext("/mkdir", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            String name = getQueryParam(exchange.getRequestURI().getQuery(), "name");
            fileManager.createFolder(exchange, user, folder != null ? folder : "", name);
        });

        // Delete
        server.createContext("/delete", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            String file = getQueryParam(exchange.getRequestURI().getQuery(), "file");
            fileManager.deleteFile(exchange, user, folder != null ? folder : "", file);
        });

        // Rename
        server.createContext("/rename", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            String old = getQueryParam(exchange.getRequestURI().getQuery(), "old");
            String neu = getQueryParam(exchange.getRequestURI().getQuery(), "new");
            fileManager.renameFile(exchange, user, folder != null ? folder : "", old, neu);
        });

        // Download
        server.createContext("/download", exchange -> {
            logRequest(exchange);
            String user = dataBaseManager.searchSession(getSessionId(exchange));
            String folder = getQueryParam(exchange.getRequestURI().getQuery(), "folder");
            String file = getQueryParam(exchange.getRequestURI().getQuery(), "file");
            fileManager.downloadFile(exchange, user, folder != null ? folder : "", file);
        });

        // Logout
        server.createContext("/logout", exchange -> {
            logRequest(exchange);
            clearAllCookies(exchange);
            dataBaseManager.deleteSession(getSessionId(exchange));
            exchange.getResponseHeaders().add("Location", "/login");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        serveStaticFolder("/icons", "frontend/icons");
    }

    // Obtener parámetro GET
    private String getQueryParam(String query, String key) {
        if (query == null || key == null) return null;
        for (String param : query.split("&")) {
            String[] kv = param.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) {
                return java.net.URLDecoder.decode(kv[1], java.nio.charset.StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    // Error de login
    private void errorlogin() {
        server.createContext("/error_login", exchange -> {
            logRequest(exchange);
            String html = Files.readString(Paths.get("frontend/errorLog.html"));
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, html.getBytes().length);
            exchange.getResponseBody().write(html.getBytes());
            exchange.close();
        });
    }

    // Iconos para el Home
    private void serveStaticFolder(String context, String folderPath) {
        server.createContext(context, exchange -> {
            String path = exchange.getRequestURI().getPath().replace(context, "");
            File file = new File(folderPath + path);
            logRequest(exchange);

            if (!file.exists() || !file.isFile()) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            // Detectar segun extensión
            String ext = path.substring(path.lastIndexOf('.') + 1).toLowerCase();
            String mime = switch (ext) {
                case "png" -> "image/png";
                case "jpg", "jpeg" -> "image/jpeg";
                case "gif" -> "image/gif";
                case "svg" -> "image/svg+xml";
                default -> "application/octet-stream";
            };

            exchange.getResponseHeaders().add("Content-Type", mime);
            exchange.sendResponseHeaders(200, file.length());

            try (OutputStream os = exchange.getResponseBody();
                 FileInputStream fis = new FileInputStream(file)) {
                fis.transferTo(os);
            }
        });
    }

    public void stopServer() {
        server.stop(0);
        System.out.println("Servidor detenido.");
    }
}
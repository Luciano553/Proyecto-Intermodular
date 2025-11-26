package org.server.Util;

import com.sun.net.httpserver.HttpExchange;
import org.server.DBconn.DataBaseManager;

import java.util.UUID;

public class Cookies {
    // Cookies
    public static void generateCookie(HttpExchange exchange, String user, DataBaseManager dataBaseManager) {
        String cookie = UUID.randomUUID().toString();
        dataBaseManager.addSession(cookie, user);

        exchange.getResponseHeaders().add("Set-Cookie", "SESSIONID=" + cookie);
    }

    public static String getSessionId(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null) return null;

        for (String c : cookieHeader.split(";")) {
            String trimmed = c.trim();
            if (trimmed.startsWith("SESSIONID=")) {
                return trimmed.substring("SESSIONID=".length());
            }
        }
        return null;
    }

    public static void clearAllCookies(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader != null) {
            String[] cookies = cookieHeader.split(";");
            for (String c : cookies) {
                String cookieName = c.split("=")[0].trim();
                exchange.getResponseHeaders().add(
                        "Set-Cookie",
                        cookieName + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict"
                );
            }
        }
    }
}

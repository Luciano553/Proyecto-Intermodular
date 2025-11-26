package org.server.DBconn;

import de.mkammerer.argon2.Argon2;
import de.mkammerer.argon2.Argon2Factory;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DataBaseManager {
    private ConexionDB connDB;

    public DataBaseManager() {}
    public DataBaseManager(String ip, int port, String user, String password, String database) {
        this.connDB = new ConexionDB(ip, port, user, password, database);
    }

    // Usuarios
    public void addUser(String username, String pass) {
        String sql = "INSERT INTO usuarios (user, password) VALUES (?, ?)";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            String password = generateHash(pass);
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    public boolean searchUser(String username, String pass) {
        boolean result = false;
        String sql = "SELECT password FROM usuarios WHERE user = ?";

        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String storedHash = rs.getString("password");
                Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);
                try {
                    result = argon2.verify(storedHash, pass);
                } finally {
                    argon2.wipeArray(pass.toCharArray());
                }
            }
        } catch (SQLException e) {
            System.err.println("Error al verificar usuario: " + e.getMessage());
        }

        return result;
    }

    public void listUser() {
        String sql = "SELECT * FROM usuarios";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            System.out.println("User-----Pass");
            while (rs.next()) {
                System.out.println(rs.getString("user") + "-----" + rs.getString("password"));
            }
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    public boolean deleteUser(String username) {
        boolean result = false;
        String sql = "DELETE FROM usuarios WHERE user = ?";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.executeUpdate();
            result = true;
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
        return result;
    }

    public String getUser(String username) {
        String result = null;
        String sql = "SELECT * FROM usuarios WHERE user = ?";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                result = "Usuario Encontrado correctamente";
            } else {
                result = "Usuario no encontrado";
            }
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
        return result;
    }

    // Sessions
    public String searchSession(String sessionId) {
        String result = null;
        String sql = "SELECT user FROM session WHERE sessionid = ?";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, sessionId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                String username = rs.getString("user");
                if (getUser(username).equals("Usuario Encontrado correctamente")) {
                    result = username;
                }
            }
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
        return result;
    }

    public void addSession(String sessionId, String username) {
        String sql = "INSERT INTO session (sessionid, user) VALUES (?, ?)";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, sessionId);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    public boolean deleteSession(String sessionId) {
        boolean result = false;
        String sql = "DELETE FROM session WHERE sessionid = ?";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.setString(1, sessionId);
            pstmt.executeUpdate();
            result = true;
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
        return result;
    }

    public void clearSession() {
        String sql = "TRUNCATE TABLE session";
        try (PreparedStatement pstmt = connDB.getConexion().prepareStatement(sql)) {
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    // Argon2
    public String generateHash(String password) {
        Argon2 argon2 = Argon2Factory.create(Argon2Factory.Argon2Types.ARGON2id);

        int iterations = 2;
        int memory = 65536; // 64MB
        int parallelism = 1;

        try {
            return argon2.hash(iterations, memory, parallelism, password);
        } finally {
            argon2.wipeArray(password.toCharArray());
        }
    }

    // Cerrar DB
    public void close() {
        connDB.closeConexion();
    }
}
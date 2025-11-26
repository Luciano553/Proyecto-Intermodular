package org.server.DBconn;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionDB {
    private Connection conexion;

    public ConexionDB(String ip, int port, String user, String pass, String DBname){
        String url = "jdbc:mysql://" + ip + ":" + port + "/";
        try {
            conexion = DriverManager.getConnection(url + DBname, user, pass);
            System.out.println("Conexion establecida");
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }

    public Connection getConexion() {
        return conexion;
    }

    public void closeConexion() {
        try {
            conexion.close();
        } catch (SQLException e) {
            System.err.println(e.getMessage());
        }
    }
}
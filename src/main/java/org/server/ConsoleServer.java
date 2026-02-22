package org.server;

import java.util.Scanner;

import org.server.DBconn.DataBaseManager;

public class ConsoleServer {
    public static String InputConsole() {
        Scanner sc = new Scanner(System.in);
        System.out.print("$ ");
        return sc.nextLine();
    }

    public static String Input(String prompt) {
        Scanner sc = new Scanner(System.in);
        System.out.print(prompt);
        return sc.nextLine();
    }

    public static DataBaseManager conectDB() {
        Scanner sc = new Scanner(System.in);
        System.out.print("Introduce IP: ");
        String ip = sc.nextLine();

        System.out.print("Introduce Puerto: ");
        int port = Integer.parseInt(sc.nextLine());

        System.out.print("Introduce Usuario: ");
        String user = sc.nextLine();

        System.out.print("Introduce Contraseña: ");
        String pass = sc.nextLine();

        System.out.print("Introduce DBname: ");
        String database = sc.nextLine();

        try {
            return new DataBaseManager(ip, port, user, pass, database);
        } catch (Exception e) {
            System.err.println(e.getMessage());
            return null;
        }
    }

    public static void main(String[] args) {
        System.out.println("Iniciando Consola...");
        System.out.println("Conectar con Base de Datos:");
        DataBaseManager db = conectDB();
        RunServer server = null;

        boolean running = true;
        while(running) {
            String Command = InputConsole();
            if (db != null){
                if(Command.equalsIgnoreCase("adduser")){
                    db.addUser(Input("Introduce Usuario: "), Input("Introduce Password: "));
                }
                else if(Command.equalsIgnoreCase("searchuser")){
                    String rs = db.getUser(Input("Introduce Usuario: "));
                    System.out.println(rs);
                }
                else if (Command.equalsIgnoreCase("listuser")) {
                    db.listUser();
                }
                else if(Command.equalsIgnoreCase("deleteuser")){
                    db.deleteUser(Input("Introduce Usuario: "));
                }
                else if(Command.equalsIgnoreCase("start")){
                    try{
                        server = new RunServer(db);
                        System.out.println("Server iniciado");
                    } catch(Exception e){
                        System.err.println(e.getMessage());
                    }
                }
                else if(Command.equalsIgnoreCase("stop")){
                    try {
                        if (server != null) {
                            server.stopServer();
                        }
                        System.out.println("Server terminado");
                    } catch (Exception e) {
                        System.err.println(e.getMessage());
                    }
                }
                else if(Command.equalsIgnoreCase("restart")){
                    try {
                        if (server != null) {
                            server.stopServer();
                            System.out.println("Server terminado");
                            server =  new RunServer(db);
                            System.out.println("Server iniciado");
                        }
                        System.out.println("Server reiniciado");
                    } catch (Exception e) {
                        System.err.println(e.getMessage());
                    }
                }
                else if(Command.equalsIgnoreCase("clearsession")){
                    db.clearSession();
                    System.out.println("Sessiones cerradas");
                }
                else if (Command.equalsIgnoreCase("clear")) {
                    for (int i = 0; i < 50; i++) System.out.println();
                }
                else if(Command.equalsIgnoreCase("help")){
                    System.out.println("Start           --Inicia el servidor https");
                    System.out.println("Restart         --Reiniciar el servidor https");
                    System.out.println("Stop            --Desconectar el servidor https");
                    System.out.println("addUser         --Agrega usuarios");
                    System.out.println("deleteUser      --Elimina usuarios");
                    System.out.println("searchUser      --Busca usuarios");
                    System.out.println("listUser        --Lista usuarios");
                    System.out.println("clearSession    --Cierra todas las sessiones");
                    System.out.println("help            --Listar comandos");
                    System.out.println("clear           --Limpia la Consola");
                    System.out.println("exit            --Salir");
                }
                else if(Command.equalsIgnoreCase("exit")){
                    db.close();
                    running = false;
                }
                else{
                    System.out.println("Command invalido");
                }
            }
        }
    }
}
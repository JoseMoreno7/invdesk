package db;

import config.Config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public final class Db {

    private static final String URL  = Config.get("db.url");
    private static final String USER = Config.get("db.user");
    private static final String PASS = Config.get("db.password");

    private Db() {}

    /** Obtiene una conexión nueva. Recuerda cerrarla con try-with-resources. */
    public static Connection getConnection() throws Exception {
        // El driver se carga solo (JDBC 4+), pero no molesta forzarlo:
        // Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        return DriverManager.getConnection(URL, USER, PASS);
    }

    /** Hace un SELECT 1 para comprobar acceso a la BD. Devuelve true si OK. */
    public static boolean ping() {
        try (Connection cn = getConnection();
             PreparedStatement ps = cn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }
}

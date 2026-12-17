package medigest.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Connexion MySQL (XAMPP : user root, mot de passe vide par défaut). */
public final class Database {
    private static final String URL = "jdbc:mysql://localhost:3306/medigest"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
            + "&useUnicode=true&characterEncoding=UTF-8";
    private static final String USER = "root";
    private static final String PASSWORD = "";

    private Database() {}

    public static Connection get() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}

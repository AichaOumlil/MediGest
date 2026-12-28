package medigest.dao;

import medigest.db.Database;
import medigest.model.Patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PatientDAO {
    public static int count() {
        try (Connection c = Database.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM patient")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static List<Patient> findAll() {
        List<Patient> list = new ArrayList<>();
        String sql = "SELECT id, nom, prenom FROM patient ORDER BY nom, prenom";
        try (Connection c = Database.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(new Patient(rs.getInt("id"), rs.getString("nom"), rs.getString("prenom")));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }
}

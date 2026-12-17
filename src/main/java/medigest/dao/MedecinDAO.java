package medigest.dao;

import medigest.db.Database;
import medigest.model.Medecin;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MedecinDAO {
    public static List<Medecin> findAll() {
        List<Medecin> list = new ArrayList<>();
        String sql = "SELECT id, nom, prenom, specialite, statut, jours FROM medecin ORDER BY nom";
        try (Connection c = Database.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Medecin(rs.getInt("id"), rs.getString("nom"), rs.getString("prenom"),
                        rs.getString("specialite"), rs.getString("statut"), rs.getString("jours")));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }
}

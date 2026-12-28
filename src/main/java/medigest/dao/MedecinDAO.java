package medigest.dao;

import medigest.db.Database;
import medigest.model.Medecin;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** La seule classe qui parle à MySQL pour les médecins. */
public class MedecinDAO {

    public static List<Medecin> findAll() {
        List<Medecin> list = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement("SELECT * FROM medecin ORDER BY nom, prenom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(new Medecin(rs.getInt("id"), rs.getString("nom"), rs.getString("prenom"),
                    rs.getString("specialite"), rs.getString("telephone")));
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    /** id = 0 → nouveau médecin (INSERT), sinon modification (UPDATE). */
    public static void save(Medecin m) {
        String sql = m.getId() == 0
                ? "INSERT INTO medecin (nom, prenom, specialite, telephone) VALUES (?,?,?,?)"
                : "UPDATE medecin SET nom=?, prenom=?, specialite=?, telephone=? WHERE id=?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, m.getNom());
            ps.setString(2, m.getPrenom());
            ps.setString(3, m.getSpecialite());
            ps.setString(4, m.getTelephone());
            if (m.getId() != 0) ps.setInt(5, m.getId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static boolean hasRendezVous(int id) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM rendez_vous WHERE medecin_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static void delete(int id) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM medecin WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }
}

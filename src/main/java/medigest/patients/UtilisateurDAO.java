package medigest.patients;

import medigest.db.Database;

import java.sql.*;

public class UtilisateurDAO {
    /** Retourne l'utilisateur si identifiant + mot de passe (SHA-256) sont corrects, sinon null. */
    public static Utilisateur authentifier(String identifiant, String motDePasse) {
        String sql = "SELECT id, identifiant, role FROM utilisateur WHERE identifiant = ? AND mot_de_passe = SHA2(?, 256)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, identifiant);
            ps.setString(2, motDePasse);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next())
                    return new Utilisateur(rs.getInt("id"), rs.getString("identifiant"),
                            RoleUtilisateur.valueOf(rs.getString("role")));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return null;
    }
}

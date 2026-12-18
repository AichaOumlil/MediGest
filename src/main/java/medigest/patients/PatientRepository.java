package medigest.patients;

import medigest.db.Database;
import medigest.model.Medecin;
import medigest.model.RendezVous;
import medigest.model.Statut;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PatientRepository {

    private static final String SELECT =
        "SELECT p.id, p.nom, p.prenom, p.telephone, p.email, p.cin, p.date_naissance, p.sexe, p.adresse, " +
        "(SELECT MAX(r.date_rdv) FROM rendez_vous r WHERE r.patient_id = p.id " +
        "   AND r.statut <> 'ANNULE' AND r.date_rdv <= CURDATE()) AS dernier_rdv " +
        "FROM patient p ";

    // ---------------- lecture ----------------
    public static int count() {
        return scalar("SELECT COUNT(*) FROM patient");
    }

    public static List<PatientFiche> findAll() {
        return query(SELECT + "ORDER BY p.nom, p.prenom");
    }

    public static PatientFiche findById(int id) {
        List<PatientFiche> l = query(SELECT + "WHERE p.id = ?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Recherche par nom, prénom, nom complet, téléphone (avec ou sans espaces) ou CIN. */
    public static List<PatientFiche> search(String motCle) {
        if (motCle == null || motCle.isBlank()) return findAll();
        String kw = motCle.trim();
        String like = "%" + kw + "%";
        String digits = kw.replaceAll("[^0-9]", "");
        String likeTel = digits.isEmpty() ? like : "%" + digits + "%";
        return query(SELECT + "WHERE p.nom LIKE ? OR p.prenom LIKE ? " +
                "OR CONCAT(p.prenom,' ',p.nom) LIKE ? OR CONCAT(p.nom,' ',p.prenom) LIKE ? " +
                "OR REPLACE(p.telephone,' ','') LIKE ? OR p.cin LIKE ? ORDER BY p.nom, p.prenom",
                like, like, like, like, likeTel, like);
    }

    /** Historique d'un patient (du plus récent au plus ancien), objets RendezVous du module de binôme. */
    public static List<RendezVous> historique(int patientId) {
        String sql = "SELECT r.id, r.date_rdv, r.heure, r.statut, r.motif, " +
            "m.id mid, m.nom mnom, m.prenom mprenom, m.specialite mspec, m.statut mstatut, m.jours mjours " +
            "FROM rendez_vous r JOIN medecin m ON m.id = r.medecin_id " +
            "WHERE r.patient_id = ? ORDER BY r.date_rdv DESC, r.heure DESC";
        List<RendezVous> list = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RendezVous r = new RendezVous();
                    r.setId(rs.getInt("id"));
                    r.setDate(rs.getDate("date_rdv").toLocalDate());
                    r.setHeure(rs.getTime("heure").toLocalTime().withSecond(0).withNano(0));
                    r.setStatut(Statut.valueOf(rs.getString("statut")));
                    r.setMotif(rs.getString("motif"));
                    r.setMedecin(new Medecin(rs.getInt("mid"), rs.getString("mnom"), rs.getString("mprenom"),
                            rs.getString("mspec"), rs.getString("mstatut"), rs.getString("mjours")));
                    list.add(r);
                }
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    // ---------------- écriture ----------------
    public static void insert(PatientFiche p) {
        String sql = "INSERT INTO patient (nom, prenom, telephone, email, cin, date_naissance, sexe, adresse) " +
                     "VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { if (k.next()) p.setId(k.getInt(1)); }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static void update(PatientFiche p) {
        String sql = "UPDATE patient SET nom=?, prenom=?, telephone=?, email=?, cin=?, date_naissance=?, sexe=?, adresse=? WHERE id=?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, p);
            ps.setInt(9, p.getId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** À appeler seulement si hasRendezVous(id) == false (la clé étrangère RESTRICT refuserait sinon). */
    public static void delete(int id) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM patient WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    // ---------------- règles de gestion ----------------
    public static boolean hasRendezVous(int id) {
        return scalar("SELECT COUNT(*) FROM rendez_vous WHERE patient_id = ?", id) > 0;
    }

    /** Vrai si ce CIN appartient déjà à un autre patient (excludeId = 0 en création). */
    public static boolean cinExists(String cin, int excludeId) {
        return scalar("SELECT COUNT(*) FROM patient WHERE cin = ? AND id <> ?", cin, excludeId) > 0;
    }

    // ---------------- outils ----------------
    private static void fill(PreparedStatement ps, PatientFiche p) throws SQLException {
        ps.setString(1, p.getNom());
        ps.setString(2, p.getPrenom());
        ps.setString(3, p.getTelephone());
        ps.setString(4, p.getEmail());
        ps.setString(5, p.getCin());
        if (p.getDateNaissance() == null) ps.setNull(6, Types.DATE); else ps.setDate(6, Date.valueOf(p.getDateNaissance()));
        if (p.getSexe() == null) ps.setNull(7, Types.VARCHAR); else ps.setString(7, p.getSexe().getLibelle());
        ps.setString(8, p.getAdresse());
    }

    private static List<PatientFiche> query(String sql, Object... params) {
        List<PatientFiche> list = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    private static int scalar(String sql, Object... params) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getInt(1) : 0; }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private static PatientFiche map(ResultSet rs) throws SQLException {
        PatientFiche p = new PatientFiche();
        p.setId(rs.getInt("id"));
        p.setNom(rs.getString("nom"));
        p.setPrenom(rs.getString("prenom"));
        p.setTelephone(rs.getString("telephone"));
        p.setEmail(rs.getString("email"));
        p.setCin(rs.getString("cin"));
        Date dn = rs.getDate("date_naissance");
        p.setDateNaissance(dn == null ? null : dn.toLocalDate());
        p.setSexe(Sexe.fromDb(rs.getString("sexe")));
        p.setAdresse(rs.getString("adresse"));
        Date dr = rs.getDate("dernier_rdv");
        p.setDernierRdv(dr == null ? null : dr.toLocalDate());
        return p;
    }
}

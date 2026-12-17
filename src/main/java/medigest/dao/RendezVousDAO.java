package medigest.dao;

import medigest.db.Database;
import medigest.model.*;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class RendezVousDAO {

    private static final String BASE =
        "SELECT r.id, r.date_rdv, r.heure, r.statut, r.motif, " +
        "p.id pid, p.nom pnom, p.prenom pprenom, " +
        "m.id mid, m.nom mnom, m.prenom mprenom, m.specialite mspec, m.statut mstatut, m.jours mjours " +
        "FROM rendez_vous r " +
        "JOIN patient p ON p.id = r.patient_id " +
        "JOIN medecin m ON m.id = r.medecin_id ";

    public static List<RendezVous> findAll() {
        return query(BASE + "ORDER BY r.date_rdv, r.heure");
    }

    public static List<RendezVous> findBetween(LocalDate from, LocalDate to) {
        return query(BASE + "WHERE r.date_rdv BETWEEN ? AND ? ORDER BY r.date_rdv, r.heure",
                Date.valueOf(from), Date.valueOf(to));
    }

    /** Nombre de RDV confirmés pour un jour donné. */
    public static int countByDate(LocalDate d) {
        return count("SELECT COUNT(*) FROM rendez_vous WHERE date_rdv = ? AND statut = 'CONFIRME'", Date.valueOf(d));
    }

    /** "En attente" = tous les RDV sauf confirmés et annulés. */
    public static int countEnAttente() {
        try (Connection c = Database.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT COUNT(*) FROM rendez_vous WHERE statut NOT IN ('CONFIRME','ANNULE')")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private static int count(String sql, Object param) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** Prochains RDV (confirmés ou en attente), à partir de maintenant. */
    public static List<RendezVous> findUpcoming(int limit) {
        Date today = Date.valueOf(LocalDate.now());
        return query(BASE + "WHERE (r.date_rdv > ? OR (r.date_rdv = ? AND r.heure >= ?)) " +
                     "AND r.statut IN ('CONFIRME','EN_ATTENTE') " +
                     "ORDER BY r.date_rdv, r.heure LIMIT " + limit,
                     today, today, Time.valueOf(LocalTime.now().withSecond(0).withNano(0)));
    }

    private static List<RendezVous> query(String sql, Object... params) {
        List<RendezVous> list = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    private static RendezVous map(ResultSet rs) throws SQLException {
        RendezVous r = new RendezVous();
        r.setId(rs.getInt("id"));
        r.setDate(rs.getDate("date_rdv").toLocalDate());
        r.setHeure(rs.getTime("heure").toLocalTime().withSecond(0).withNano(0));
        r.setStatut(Statut.valueOf(rs.getString("statut")));
        r.setMotif(rs.getString("motif"));
        r.setPatient(new Patient(rs.getInt("pid"), rs.getString("pnom"), rs.getString("pprenom")));
        r.setMedecin(new Medecin(rs.getInt("mid"), rs.getString("mnom"), rs.getString("mprenom"),
                rs.getString("mspec"), rs.getString("mstatut"), rs.getString("mjours")));
        return r;
    }

    public static void insert(RendezVous r) {
        String sql = "INSERT INTO rendez_vous (patient_id, medecin_id, date_rdv, heure, statut, motif) VALUES (?,?,?,?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    public static void update(RendezVous r) {
        String sql = "UPDATE rendez_vous SET patient_id=?, medecin_id=?, date_rdv=?, heure=?, statut=?, motif=? WHERE id=?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);
            ps.setInt(7, r.getId());
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    private static void fill(PreparedStatement ps, RendezVous r) throws SQLException {
        ps.setInt(1, r.getPatient().getId());
        ps.setInt(2, r.getMedecin().getId());
        ps.setDate(3, Date.valueOf(r.getDate()));
        ps.setTime(4, Time.valueOf(r.getHeure()));
        ps.setString(5, r.getStatut().name());
        ps.setString(6, r.getMotif());
    }

    /** Vrai si le médecin a déjà un RDV (non annulé) à ce créneau. excludeId = -1 pour une création. */
    public static boolean creneauPris(int medecinId, LocalDate date, LocalTime heure, int excludeId) {
        String sql = "SELECT COUNT(*) FROM rendez_vous WHERE medecin_id=? AND date_rdv=? AND heure=? " +
                     "AND statut <> 'ANNULE' AND id <> ?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, medecinId);
            ps.setDate(2, Date.valueOf(date));
            ps.setTime(3, Time.valueOf(heure));
            ps.setInt(4, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }
}

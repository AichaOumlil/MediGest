package medigest.dao;

import medigest.db.Database;
import medigest.model.*;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DAO = "Data Access Object" : la SEULE classe qui parle à MySQL pour les rendez-vous.
 * Les contrôleurs (Dashboard, Liste, Calendrier, Formulaire) n'écrivent jamais de SQL :
 * ils appellent les méthodes de cette classe.
 *
 * Toutes les méthodes sont "static" → on les appelle directement : RendezVousDAO.findAll()
 */
public class RendezVousDAO {

    /**
     * Début commun de toutes les requêtes SELECT.
     * On récupère le RDV (r) + les infos du patient (p) grâce au JOIN.
     * Les alias (pid, pnom, pprenom) évitent les conflits de noms de colonnes ("nom" existe une fois chez le patient).
     * Chaque méthode de lecture ajoute ensuite sa propre fin : WHERE ... ORDER BY ...
     */
    private static final String BASE =
        "SELECT r.id, r.date_rdv, r.heure, r.statut, r.motif, " +
        "p.id pid, p.nom pnom, p.prenom pprenom, " +
        "m.id mid, m.nom mnom, m.prenom mprenom, m.specialite mspec, m.telephone mtel " +
        "FROM rendez_vous r " +
        "JOIN patient p ON p.id = r.patient_id " +
        "LEFT JOIN medecin m ON m.id = r.medecin_id ";

    // =====================================================================
    //                              LECTURE
    // =====================================================================

    /** Tous les rendez-vous, du plus ancien au plus récent (utilisé par la page "Liste"). */
    public static List<RendezVous> findAll() {
        return query(BASE + "ORDER BY r.date_rdv, r.heure");
    }

    /** Les rendez-vous entre deux dates (incluses). Utilisé par le calendrier (mois / semaine / jour). */
    public static List<RendezVous> findBetween(LocalDate from, LocalDate to) {
        return query(BASE + "WHERE r.date_rdv BETWEEN ? AND ? ORDER BY r.date_rdv, r.heure",
                Date.valueOf(from), Date.valueOf(to));
    }

    /** Historique d'un patient (fiche patient), du plus récent au plus ancien. */
    public static List<RendezVous> findByPatient(int patientId) {
        return query(BASE + "WHERE r.patient_id = ? ORDER BY r.date_rdv DESC, r.heure DESC", patientId);
    }

    // ---------------------- statistiques du tableau de bord ----------------------

    /** Nombre de RDV CONFIRMÉS pour un jour donné (carte "Rendez-vous aujourd'hui" du dashboard). */
    public static int countByDate(LocalDate d) {
        return count("SELECT COUNT(*) FROM rendez_vous WHERE date_rdv = ? AND statut = 'CONFIRME'", Date.valueOf(d));
    }

    /** Nombre de RDV au statut EN_ATTENTE (carte "En attente" du dashboard). */
    public static int countEnAttente() {
        // try-with-resources : la connexion, le statement et le résultat sont fermés automatiquement
        try (Connection c = Database.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT COUNT(*) FROM rendez_vous WHERE statut = 'EN_ATTENTE'")) {
            rs.next();                 // on se place sur la 1re (et unique) ligne du résultat
            return rs.getInt(1);       // 1re colonne = le COUNT(*)
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** Méthode utilitaire privée : exécute un "SELECT COUNT(*)" qui a UN seul paramètre (le ?). */
    private static int count(String sql, Object param) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);    // remplace le "?" de la requête par la valeur
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /**
     * Les prochains RDV (confirmés ou en attente) à partir de MAINTENANT.
     * limit = nombre maximum de lignes (le dashboard demande 5).
     * Condition : date dans le futur, OU aujourd'hui avec une heure qui n'est pas encore passée.
     */
    public static List<RendezVous> findUpcoming(int limit) {
        Date today = Date.valueOf(LocalDate.now());
        return query(BASE + "WHERE (r.date_rdv > ? OR (r.date_rdv = ? AND r.heure >= ?)) " +
                     "AND r.statut IN ('CONFIRME','EN_ATTENTE') " +
                     "ORDER BY r.date_rdv, r.heure LIMIT " + limit,
                     today, today, Time.valueOf(LocalTime.now().withSecond(0).withNano(0)));
    }

    /**
     * Exécute une requête SELECT et transforme chaque ligne en objet RendezVous.
     * "Object... params" = nombre variable de paramètres, qui remplacent les "?" dans l'ordre.
     * Utiliser des "?" (requête préparée) protège contre l'injection SQL.
     */
    private static List<RendezVous> query(String sql, Object... params) {
        List<RendezVous> list = new ArrayList<>();
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);  // les "?" commencent à 1
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));   // une ligne SQL → un objet RendezVous
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
        return list;
    }

    /** Convertit la ligne courante du ResultSet en objet RendezVous. */
    private static RendezVous map(ResultSet rs) throws SQLException {
        RendezVous r = new RendezVous();
        r.setId(rs.getInt("id"));
        r.setDate(rs.getDate("date_rdv").toLocalDate());
        // withSecond(0).withNano(0) : MySQL renvoie "09:00:00", on garde seulement "09:00"
        r.setHeure(rs.getTime("heure").toLocalTime().withSecond(0).withNano(0));
        r.setStatut(Statut.valueOf(rs.getString("statut")));   // texte "CONFIRME" → valeur de l'enum
        r.setMotif(rs.getString("motif"));
        r.setPatient(new Patient(rs.getInt("pid"), rs.getString("pnom"), rs.getString("pprenom")));
        if (rs.getObject("mid") != null)
            r.setMedecin(new Medecin(rs.getInt("mid"), rs.getString("mnom"), rs.getString("mprenom"),
                    rs.getString("mspec"), rs.getString("mtel")));
        return r;
    }

    // =====================================================================
    //                              ÉCRITURE
    // =====================================================================

    /** Ajoute un nouveau rendez-vous dans la base. */
    public static void insert(RendezVous r) {
        String sql = "INSERT INTO rendez_vous (patient_id, date_rdv, heure, statut, motif, medecin_id) VALUES (?,?,?,?,?,?)";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);               // remplit les 5 "?"
            ps.executeUpdate();        // exécute l'INSERT
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** Modifie un rendez-vous existant (identifié par son id). Sert aussi à "annuler" (statut → ANNULE). */
    public static void update(RendezVous r) {
        String sql = "UPDATE rendez_vous SET patient_id=?, date_rdv=?, heure=?, statut=?, motif=?, medecin_id=? WHERE id=?";
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, r);
            ps.setInt(7, r.getId());   // 7e "?" = le WHERE id=?
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** Remplit les 5 premiers "?" (partagés entre INSERT et UPDATE) avec les valeurs du RDV. */
    private static void fill(PreparedStatement ps, RendezVous r) throws SQLException {
        ps.setInt(1, r.getPatient().getId());
        ps.setDate(2, Date.valueOf(r.getDate()));
        ps.setTime(3, Time.valueOf(r.getHeure()));
        ps.setString(4, r.getStatut().name());   // name() = "EN_ATTENTE" (et non le libellé "En attente")
        ps.setString(5, r.getMotif());
        ps.setInt(6, r.getMedecin().getId());
    }

    /**
     * Un RDV dure 30 minutes : vérifie si le créneau (date + heure) est déjà occupé par un autre RDV NON annulé.
     * excludeId = id du RDV qu'on est en train de modifier (pour ne pas se bloquer soi-même) ;
     *             -1 pour une création (aucun RDV à exclure).
     * @return true si le créneau est déjà pris.
     */
    public static boolean creneauPris(LocalDate date, LocalTime heure, int medecinId, int excludeId) {
        String sql = "SELECT COUNT(*) FROM rendez_vous WHERE date_rdv=? " +
                     "AND ABS(TIME_TO_SEC(TIMEDIFF(heure, ?))) < 1800 " +   // moins de 30 min d'écart
                     "AND statut <> 'ANNULE' AND id <> ? AND medecin_id = ?";   // créneau par médecin
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.setTime(2, Time.valueOf(heure));
            ps.setInt(3, excludeId);
            ps.setInt(4, medecinId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;   // plus de 0 résultat = il y a déjà un RDV
            }
        } catch (SQLException e) { throw new RuntimeException(e); }
    }

    /** Suppression définitive (bouton "Supprimer" de la liste). */
    public static void delete(int id) {
        try (Connection c = Database.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM rendez_vous WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) { throw new RuntimeException(e); }
    }
}

package medigest.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import medigest.dao.PatientDAO;
import medigest.dao.RendezVousDAO;
import medigest.model.RendezVous;
import medigest.util.Ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Contrôleur de la page "Tableau de bord" (liée à Dashboard.fxml).
 *
 * La page affiche :
 *   1) 3 cartes de statistiques : nombre de patients, RDV d'aujourd'hui, RDV en attente ;
 *   2) la liste des 5 prochains rendez-vous.
 *
 * Principe JavaFX : le fichier .fxml dessine l'écran, ce contrôleur le remplit avec les données.
 */
public class DashboardController {

    // @FXML = ces variables sont reliées aux composants du fichier Dashboard.fxml
    // grâce à leur fx:id (même nom des deux côtés).
    @FXML private Label lblPatients, lblAujourdhui, lblEnAttente;   // les 3 chiffres des cartes
    @FXML private VBox listeRdv;                                    // conteneur vide qu'on remplit avec les lignes de RDV

    // Format de date court en français, ex : "18 déc."
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.FRENCH);

    /**
     * initialize() est appelée automatiquement par JavaFX juste après le chargement du .fxml.
     * C'est ici qu'on va chercher les données dans la base et qu'on les affiche.
     */
    @FXML
    private void initialize() {
        try {
            // --- 1) les 3 cartes de statistiques (chaque chiffre vient d'une requête SQL dans un DAO) ---
            lblPatients.setText(String.valueOf(PatientDAO.count()));
            lblAujourdhui.setText(String.valueOf(RendezVousDAO.countByDate(LocalDate.now())));
            lblEnAttente.setText(String.valueOf(RendezVousDAO.countEnAttente()));

            // --- 2) la liste des 5 prochains rendez-vous ---
            List<RendezVous> next = RendezVousDAO.findUpcoming(5);
            if (next.isEmpty()) {
                // aucun RDV à venir → on affiche un message à la place de la liste
                Label none = new Label("Aucun rendez-vous à venir.");
                none.getStyleClass().add("subtitle");   // style défini dans style.css
                listeRdv.getChildren().add(none);
            }
            // pour chaque RDV, on construit une ligne (row) et on l'ajoute à la liste
            for (RendezVous r : next) listeRdv.getChildren().add(row(r));
        } catch (RuntimeException e) {
            // si MySQL n'est pas démarré, les DAO lancent une exception → on prévient l'utilisateur
            Ui.error("Connexion à MySQL impossible.\nVérifiez que MySQL est démarré dans XAMPP.\n\n" + e.getMessage());
        }
    }

    /**
     * Construit UNE ligne de la liste "Prochains rendez-vous" :
     *   [ Nom du patient ] [ Date · Heure ] ............ [ Badge statut ]
     */
    private HBox row(RendezVous r) {
        // nom du patient (en gras grâce à la classe CSS "row-name")
        Label name = new Label(r.getPatient().getNomComplet());
        name.getStyleClass().add("row-name");
        name.setPrefWidth(220);

        // date lisible + heure, ex : "Demain · 10:00"
        Label when = new Label(dayLabel(r.getDate()) + " · " + r.getHeure());
        when.setPrefWidth(170);

        // Region = espace vide qui s'étire (Priority.ALWAYS) et pousse le badge tout à droite
        Region sp = new Region();
        HBox.setHgrow(sp, javafx.scene.layout.Priority.ALWAYS);

        // HBox = conteneur horizontal ; 12 = espace en pixels entre les éléments
        // Ui.badge(...) crée la petite étiquette colorée du statut (Confirmé, En attente...)
        Label medecin = new Label(r.nomMedecin());
        HBox row = new HBox(12, name, when, medecin, sp, Ui.badge(r.getStatut()));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("appt-row");

        // clic sur la ligne → ouvre le formulaire de modification de ce RDV
        // (showForm(r, null) : r = RDV à modifier, null = pas de date par défaut)
        row.setOnMouseClicked(e -> MainController.get().showForm(r, null));
        return row;
    }

    /** Transforme une date en texte : "Aujourd'hui", "Demain", ou "dd MMM" pour les autres jours. */
    private String dayLabel(LocalDate d) {
        LocalDate today = LocalDate.now();
        if (d.equals(today)) return "Aujourd'hui";
        if (d.equals(today.plusDays(1))) return "Demain";
        return d.format(DATE_FMT);
    }
}

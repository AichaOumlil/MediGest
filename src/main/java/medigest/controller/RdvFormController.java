package medigest.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import medigest.dao.PatientDAO;
import medigest.dao.MedecinDAO;
import medigest.model.Medecin;
import medigest.dao.RendezVousDAO;
import medigest.model.Patient;
import medigest.model.RendezVous;
import medigest.model.Statut;
import medigest.util.Ui;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Formulaire partagé : "Nouveau rendez-vous" ET "Modifier le rendez-vous" (liée à RdvForm.fxml).
 * Le même écran sert aux deux cas :
 *   - editing == null  → on CRÉE un nouveau RDV ;
 *   - editing != null  → on MODIFIE le RDV existant (le statut et le bouton "Annuler le rendez-vous" apparaissent).
 */
public class RdvFormController {

    // ---- composants du fichier RdvForm.fxml (reliés par leur fx:id) ----
    // err... = petits messages d'erreur rouges affichés sous chaque champ
    @FXML private Label lblTitre, errGlobal, errPatient, errDate, errHeure;
    @FXML private ComboBox<Patient> cbPatient;    // liste déroulante des patients
    @FXML private DatePicker dpDate;              // calendrier de choix de date
    @FXML private TextField tfHeure;              // saisie de l'heure (hh:mm)
    @FXML private ComboBox<Medecin> cbMedecin;
    @FXML private Label errMedecin;
    @FXML private ComboBox<Statut> cbStatut;      // liste déroulante du statut (visible seulement en modification)
    @FXML private TextArea taMotif;               // motif de la consultation
    @FXML private VBox boxStatut;                 // bloc contenant le statut (caché en création)
    @FXML private Button btnAnnulerRdv;           // bouton rouge "Annuler le rendez-vous" (caché en création)

    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private RendezVous editing;   // le RDV qu'on modifie ; null = on est en train d'en créer un nouveau

    /** Appelée automatiquement quand l'écran est chargé : prépare les listes et le sélecteur de date. */
    @FXML
    private void initialize() {
        try {
            // remplit la liste déroulante avec tous les patients de la base
            cbPatient.setItems(FXCollections.observableArrayList(PatientDAO.findAll()));
            cbMedecin.setItems(FXCollections.observableArrayList(MedecinDAO.findAll()));
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\n" + e.getMessage());
        }

        // la liste des statuts = les 4 valeurs de l'enum ; par défaut "En attente"
        cbStatut.setItems(FXCollections.observableArrayList(Statut.values()));
        cbStatut.setValue(Statut.EN_ATTENTE);

        // --- format de la date : l'utilisateur tape "jj/mm/aaaa" ---
        dpDate.setPromptText("jj/mm/aaaa");
        // le "converter" traduit LocalDate ⇄ texte dans les deux sens
        dpDate.setConverter(new StringConverter<LocalDate>() {
            @Override public String toString(LocalDate d) { return d == null ? "" : FR.format(d); }
            @Override public LocalDate fromString(String s) {
                try { return s == null || s.isBlank() ? null : LocalDate.parse(s.trim(), FR); }
                catch (Exception e) { return null; }   // texte invalide → null (l'erreur sera affichée à l'enregistrement)
            }
        });

        // grise et désactive les dimanches dans le calendrier déroulant
        // (le cabinet est fermé le dimanche : le calendrier de l'application n'affiche que Lun → Sam)
        dpDate.setDayCellFactory(p -> new DateCell() {
            @Override public void updateItem(LocalDate d, boolean empty) {
                super.updateItem(d, empty);
                if (!empty && d.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    setDisable(true);
                    setStyle("-fx-opacity: 0.35;");
                }
            }
        });
    }

    // =====================================================================
    //   appelé par MainController (voir showForm) pour pré-remplir le formulaire
    // =====================================================================

    /** Mode MODIFICATION : on reçoit un RDV existant et on remplit tous les champs avec ses valeurs. */
    public void setRendezVous(RendezVous r) {
        this.editing = r;
        lblTitre.setText("Modifier le rendez-vous");
        Ui.setShown(boxStatut, true);        // on montre le choix du statut
        Ui.setShown(btnAnnulerRdv, true);    // et le bouton "Annuler le rendez-vous"

        cbPatient.setValue(r.getPatient());
        cbMedecin.setValue(r.getMedecin());
        dpDate.setValue(r.getDate());
        tfHeure.setText(r.getHeure().toString());
        cbStatut.setValue(r.getStatut());
        taMotif.setText(r.getMotif());
    }

    /** Utilisé depuis la fiche patient : patient déjà choisi. */
    public void setPatient(Patient p) { cbPatient.setValue(p); }

    /** Mode CRÉATION depuis le calendrier : la date du jour sélectionné est déjà remplie. */
    public void setDefaultDate(LocalDate d) {
        // dimanche = cabinet fermé : on propose le lundi
        dpDate.setValue(d.getDayOfWeek() == DayOfWeek.SUNDAY ? d.plusDays(1) : d);
    }

    // =====================================================================
    //                              ACTIONS
    // =====================================================================

    /** Bouton "Enregistrer" : 1) valide les champs  2) vérifie le créneau  3) INSERT ou UPDATE en base. */
    @FXML
    private void enregistrer() {
        clearErrors();      // on efface les anciens messages d'erreur
        boolean ok = true;  // passe à false dès qu'un champ est invalide

        // ---- lecture des champs ----
        Patient p = cbPatient.getValue();
        // on lit le TEXTE tapé dans le DatePicker (getEditor) puis on le convertit en date
        LocalDate d = dpDate.getConverter().fromString(dpDate.getEditor().getText());
        String t = tfHeure.getText() == null ? "" : tfHeure.getText().trim();
        LocalTime h = null;

        // ---- validation : on affiche l'erreur sous le champ concerné ----
        if (p == null) { Ui.showError(errPatient, cbPatient, "Veuillez choisir un patient."); ok = false; }
        Medecin m = cbMedecin.getValue();
        if (m == null) { Ui.showError(errMedecin, cbMedecin, "Veuillez choisir un médecin."); ok = false; }
        if (d == null) {
            Ui.showError(errDate, dpDate, "Date invalide (jj/mm/aaaa)."); ok = false;
        } else if (d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            Ui.showError(errDate, dpDate, "Le cabinet est fermé le dimanche."); ok = false;
        }
        // expression régulière : "9:30", "09:30", "23:59" acceptés ; "25:00" ou "9h30" refusés
        if (!t.matches("([01]?\\d|2[0-3]):[0-5]\\d")) {
            Ui.showError(errHeure, tfHeure, "Heure invalide (hh:mm)."); ok = false;
        } else {
            // "9:30" (4 caractères) → "09:30" pour que LocalTime.parse l'accepte
            h = LocalTime.parse(t.length() == 4 ? "0" + t : t);
        }
        // horaires du cabinet : de 08:00 à 18:00 (dernier RDV à 17:30)
        if (h != null && (h.isBefore(LocalTime.of(8, 0)) || h.isAfter(LocalTime.of(17, 30)))) {
            Ui.showError(errHeure, tfHeure, "Horaires : 08:00 à 17:30."); ok = false;
        }
        // pas de date passée (on ne vérifie pas si la date et l'heure d'un ancien RDV restent les mêmes)
        boolean deplace = editing == null
                || (d != null && !d.equals(editing.getDate()))
                || (h != null && !h.equals(editing.getHeure()));
        if (deplace && d != null && h != null && LocalDateTime.of(d, h).isBefore(LocalDateTime.now())) {
            Ui.showError(errDate, dpDate, "Impossible de prendre un RDV dans le passé."); ok = false;
        }
        if (!ok) return;   // au moins une erreur → on s'arrête, l'utilisateur corrige

        // un nouveau RDV est toujours "En attente" ; en modification on prend le statut choisi
        Statut statut = editing == null ? Statut.EN_ATTENTE : cbStatut.getValue();
        try {
            // ---- vérification du créneau : pas deux RDV à la même date + heure ----
            // (un RDV annulé ne bloque pas le créneau ; en modification on s'exclut soi-même avec excludeId)
            int excludeId = editing == null ? -1 : editing.getId();
            if (statut != Statut.ANNULE && RendezVousDAO.creneauPris(d, h, m.getId(), excludeId)) {
                errGlobal.setText("Ce créneau est déjà pris. Choisissez une autre heure.");
                Ui.setShown(errGlobal, true);
                Ui.showError(errHeure, tfHeure, "Créneau indisponible (" + h + ").");
                return;
            }
            // ---- on remplit l'objet RendezVous (le même objet si modification, un nouveau sinon) ----
            RendezVous r = editing != null ? editing : new RendezVous();
            r.setPatient(p); r.setMedecin(m); r.setDate(d); r.setHeure(h);
            r.setStatut(statut);
            r.setMotif(taMotif.getText() == null ? "" : taMotif.getText().trim());
            // création → INSERT ; modification → UPDATE
            if (editing == null) RendezVousDAO.insert(r); else RendezVousDAO.update(r);
        } catch (RuntimeException e) {
            Ui.error("Erreur lors de l'enregistrement :\n" + e.getMessage());
            return;
        }
        fermer();   // succès → retour à la page précédente (liste, calendrier ou dashboard)
    }

    /** Bouton rouge "Annuler le rendez-vous" : on ne supprime pas la ligne, on passe son statut à "Annulé". */
    @FXML
    private void annulerRendezVous() {
        if (editing == null) return;   // sécurité : rien à annuler en mode création
        // Ui.confirm affiche une boîte "Retour / Oui, annuler" et renvoie true si on confirme
        if (Ui.confirm("Annuler ce rendez-vous ? Son statut passera à « Annulé ».", "Oui, annuler")) {
            try {
                editing.setStatut(Statut.ANNULE);
                RendezVousDAO.update(editing);
            } catch (RuntimeException e) {
                Ui.error("Erreur : " + e.getMessage());
                return;
            }
            fermer();
        }
    }

    /** Bouton "Annuler" (gris) : quitte le formulaire sans rien enregistrer. */
    @FXML private void retour() { fermer(); }

    /** Ferme la fenêtre pop-up. */
    private void fermer() { lblTitre.getScene().getWindow().hide(); }

    /** Cache tous les messages d'erreur et retire le contour rouge des champs. */
    private void clearErrors() {
        Ui.setShown(errGlobal, false);
        Ui.clearError(errPatient, cbPatient);
        Ui.clearError(errDate, dpDate);
        Ui.clearError(errMedecin, cbMedecin);
        Ui.clearError(errHeure, tfHeure);
    }
}

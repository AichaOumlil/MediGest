package medigest.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import medigest.model.RendezVous;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur de la fenêtre principale (liée à Main.fxml) : la barre latérale à gauche + la zone de contenu à droite.
 * Il sert de "chef d'orchestre" de la navigation : quand on clique sur un bouton du menu,
 * il charge le bon écran (.fxml) dans la zone de contenu ("contentArea").
 */
public class MainController {
    // "singleton" : une seule instance, accessible partout via MainController.get()
    // → les autres contrôleurs l'utilisent pour changer de page (ex : MainController.get().showForm(...))
    private static MainController instance;
    public static MainController get() { return instance; }

    @FXML private StackPane contentArea;   // zone à droite : on y remplace la page affichée

    // Page d'où l'on vient : sert au bouton "retour" du formulaire de rendez-vous (voir goBack)
    private enum Page { DASHBOARD, LISTE, CALENDRIER }
    private Page lastPage = Page.LISTE;

    // les 3 boutons du menu à gauche
    @FXML private Button btnDashboard, btnPatients, btnRdv;

    /** Appelée au démarrage : mémorise l'instance et affiche le tableau de bord. */
    @FXML
    private void initialize() {
        instance = this;
        showDashboard();
    }

    // ---- navigation sidebar (les boutons du menu appellent ces méthodes via onAction dans Main.fxml) ----
    @FXML public void showDashboard() { lastPage = Page.DASHBOARD; load("Dashboard.fxml", btnDashboard); }
    @FXML public void showPatients()  { placeholder("Patients", btnPatients); }   // remplacé par le vrai module dans PatientsNav
    @FXML public void showRdvList()   { lastPage = Page.LISTE; load("RdvList.fxml", btnRdv); }

    // ---- navigation interne (espace rendez-vous) ----
    public void showCalendrier() { lastPage = Page.CALENDRIER; load("Calendrier.fxml", btnRdv); }

    /** Retour à la dernière page (liste, calendrier ou dashboard) d'où on a ouvert le formulaire. */
    public void goBack() {
        switch (lastPage) {
            case CALENDRIER -> showCalendrier();
            case DASHBOARD -> showDashboard();
            default -> showRdvList();
        }
    }

    /** r = null → création ; sinon modification. defaultDate peut être null. */
    public void showForm(RendezVous r, LocalDate defaultDate) {
        RdvFormController c = load("RdvForm.fxml", btnRdv);   // charge l'écran du formulaire et récupère son contrôleur
        if (c == null) return;
        if (r != null) c.setRendezVous(r);                       // modification : on pré-remplit avec le RDV
        else if (defaultDate != null) c.setDefaultDate(defaultDate);   // création : on pré-remplit seulement la date
    }

    // ---- helpers ----

    /**
     * Charge /view/<fxml> dans la zone de contenu, met le bouton du menu en surbrillance
     * et renvoie le contrôleur de la page chargée (le type T est deviné automatiquement).
     */
    private <T> T load(String fxml, Button active) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/" + fxml));
            Parent root = loader.load();
            contentArea.getChildren().setAll(root);   // remplace l'ancienne page par la nouvelle
            markActive(active);
            return loader.getController();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger " + fxml, e);
        }
    }

    /** Page provisoire "à développer" (titre + petit message). */
    private void placeholder(String title, Button active) {
        Label t = new Label(title);
        t.getStyleClass().add("page-title");
        Label s = new Label("Cette page sera développée ensuite.");
        s.getStyleClass().add("subtitle");
        VBox box = new VBox(8, t, s);
        box.setPadding(new Insets(28, 32, 28, 32));
        contentArea.getChildren().setAll(box);
        markActive(active);
    }

    /** Met en surbrillance le bouton de la page affichée (et l'enlève aux autres). */
    private void markActive(Button active) {
        for (Button b : List.of(btnDashboard, btnPatients, btnRdv))
            b.getStyleClass().remove("sidebar-btn-active");
        active.getStyleClass().add("sidebar-btn-active");
    }
}

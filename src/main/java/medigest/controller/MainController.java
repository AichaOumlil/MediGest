package medigest.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import medigest.model.Patient;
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
    @FXML private Button btnDashboard, btnPatients, btnRdv, btnMedecins, btnCalendrier;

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

    @FXML public void showMedecins()  { load("Medecins.fxml", btnMedecins); }

    // ---- navigation interne (espace rendez-vous) ----
    @FXML public void showCalendrier() { lastPage = Page.CALENDRIER; load("Calendrier.fxml", btnCalendrier); }

    /** Retour à la dernière page (liste, calendrier ou dashboard) d'où on a ouvert le formulaire. */
    public void goBack() {
        switch (lastPage) {
            case CALENDRIER -> showCalendrier();
            case DASHBOARD -> showDashboard();
            default -> showRdvList();
        }
    }

    /** Ouvre le formulaire en pop-up. r = null → création ; sinon modification. */
    public void showForm(RendezVous r, LocalDate defaultDate) {
        ouvrirPopup(r, defaultDate, null, this::goBack);   // à la fermeture : on recharge la page
    }

    /**
     * Fenêtre modale : la fenêtre principale est bloquée tant que le pop-up est ouvert.
     * patient peut être null ; apres = ce qu'on fait après la fermeture.
     */
    public void ouvrirPopup(RendezVous r, LocalDate defaultDate, Patient patient, Runnable apres) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/RdvForm.fxml"));
            ScrollPane root = new ScrollPane(loader.load());
            root.setFitToWidth(true);
            root.setFitToHeight(true);
            RdvFormController c = loader.getController();
            if (r != null) c.setRendezVous(r);
            else if (defaultDate != null) c.setDefaultDate(defaultDate);
            if (patient != null) c.setPatient(patient);

            Stage popup = new Stage();
            popup.initOwner(contentArea.getScene().getWindow());
            popup.initModality(Modality.WINDOW_MODAL);
            popup.setTitle("MediGest - Rendez-vous");
            Scene scene = new Scene(root, 680, 660);
            scene.getStylesheets().setAll(contentArea.getScene().getStylesheets());   // même style CSS
            popup.setScene(scene);
            popup.showAndWait();   // le code attend ici jusqu'à la fermeture
            apres.run();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger RdvForm.fxml", e);
        }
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
        for (Button b : List.of(btnDashboard, btnPatients, btnRdv, btnMedecins, btnCalendrier))
            b.getStyleClass().remove("sidebar-btn-active");
        active.getStyleClass().add("sidebar-btn-active");
    }
}

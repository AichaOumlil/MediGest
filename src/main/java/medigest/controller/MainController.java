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

public class MainController {
    private static MainController instance;
    public static MainController get() { return instance; }

    @FXML private StackPane contentArea;
    private enum Page { DASHBOARD, LISTE, CALENDRIER }
    private Page lastPage = Page.LISTE;

    @FXML private Button btnDashboard, btnPatients, btnRdv, btnMedecins;

    @FXML
    private void initialize() {
        instance = this;
        showDashboard();
    }

    // ---- navigation sidebar ----
    @FXML public void showDashboard() { lastPage = Page.DASHBOARD; load("Dashboard.fxml", btnDashboard); }
    @FXML public void showPatients()  { placeholder("Patients", btnPatients); }
    @FXML public void showMedecins()  { placeholder("Médecins", btnMedecins); }
    @FXML public void showRdvList()   { lastPage = Page.LISTE; load("RdvList.fxml", btnRdv); }

    // ---- navigation interne (espace rendez-vous) ----
    public void showCalendrier() { lastPage = Page.CALENDRIER; load("Calendrier.fxml", btnRdv); }

    /** Retour à la dernière page (liste ou calendrier) d'où on a ouvert le formulaire. */
    public void goBack() {
        switch (lastPage) {
            case CALENDRIER -> showCalendrier();
            case DASHBOARD -> showDashboard();
            default -> showRdvList();
        }
    }

    /** r = null → création ; sinon modification. defaultDate peut être null. */
    public void showForm(RendezVous r, LocalDate defaultDate) {
        RdvFormController c = load("RdvForm.fxml", btnRdv);
        if (c == null) return;
        if (r != null) c.setRendezVous(r);
        else if (defaultDate != null) c.setDefaultDate(defaultDate);
    }

    // ---- helpers ----
    private <T> T load(String fxml, Button active) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/" + fxml));
            Parent root = loader.load();
            contentArea.getChildren().setAll(root);
            markActive(active);
            return loader.getController();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger " + fxml, e);
        }
    }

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

    private void markActive(Button active) {
        for (Button b : List.of(btnDashboard, btnPatients, btnRdv, btnMedecins))
            b.getStyleClass().remove("sidebar-btn-active");
        active.getStyleClass().add("sidebar-btn-active");
    }
}

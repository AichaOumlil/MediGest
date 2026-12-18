package medigest.patients;

import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import medigest.MediGestApp;
import medigest.model.Patient;

import java.io.IOException;
import java.util.List;

/**
 * Branche le module Patients sur l'application existante SANS modifier ses fichiers :
 * on retrouve la zone de contenu et les boutons de la barre latérale via leur fx:id.
 */
public final class PatientsNav {
    private static StackPane content;
    private static Parent root;

    private PatientsNav() {}

    /** À appeler juste après le chargement de /view/Main.fxml. */
    public static void install(Parent mainRoot) {
        root = mainRoot;
        content = (StackPane) root.lookup("#contentArea");

        // « Patients » : remplace la page provisoire par la vraie page
        Button btnPatients = (Button) root.lookup("#btnPatients");
        btnPatients.setOnAction(e -> showList());

        // utilisateur connecté + déconnexion en bas de la barre latérale
        Button btnMedecins = (Button) root.lookup("#btnMedecins");
        Pane sidebar = (Pane) btnMedecins.getParent();
        Region espace = new Region();
        VBox.setVgrow(espace, Priority.ALWAYS);
        Label user = new Label(Session.get() == null ? "" :
                Session.get().getIdentifiant() + " · " + Session.get().getRole().name().toLowerCase());
        user.getStyleClass().add("sidebar-user");
        Button logout = new Button("Déconnexion");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.getStyleClass().add("sidebar-btn");
        logout.setOnAction(e -> MediGestApp.showLogin());
        sidebar.getChildren().addAll(espace, user, logout);
    }

    // ---------------------------------------------------------------- pages
    public static void showList() { show("Patients", "#btnPatients"); }

    /** p = null → nouveau patient. */
    public static void showForm(PatientFiche p) {
        PatientFormController c = show("PatientForm", "#btnPatients");
        if (c != null) c.init(p);
    }

    public static void showDetail(int idPatient) {
        PatientDetailController c = show("PatientDetail", "#btnPatients");
        if (c != null) c.setPatient(idPatient);
    }

    /** Ouvre le formulaire de rendez-vous de l'autre module avec ce patient déjà choisi. */
    @SuppressWarnings("unchecked")
    public static void openRdv(PatientFiche p) {
        try {
            Parent page = FXMLLoader.load(PatientsNav.class.getResource("/view/RdvForm.fxml"));
            ComboBox<Patient> cb = (ComboBox<Patient>) page.lookup("#cbPatient");
            if (cb != null) cb.setValue(p.toRdvPatient());
            content.getChildren().setAll(page);
            markActive("#btnRdv");
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger RdvForm.fxml", e);
        }
    }

    // ---------------------------------------------------------------- helpers
    private static <T> T show(String fxml, String nav) {
        try {
            FXMLLoader loader = new FXMLLoader(PatientsNav.class.getResource("/view/patients/" + fxml + ".fxml"));
            Parent page = loader.load();
            content.getChildren().setAll(page);
            markActive(nav);
            return loader.getController();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger " + fxml + ".fxml", e);
        }
    }

    private static void markActive(String activeId) {
        for (String id : List.of("#btnDashboard", "#btnPatients", "#btnRdv", "#btnMedecins")) {
            Node b = root.lookup(id);
            b.getStyleClass().remove("sidebar-btn-active");
            if (id.equals(activeId)) b.getStyleClass().add("sidebar-btn-active");
        }
    }
}

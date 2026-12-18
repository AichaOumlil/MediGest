package medigest;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import medigest.patients.PatientsNav;
import medigest.patients.Session;
import medigest.patients.Utilisateur;

import java.io.IOException;

/**
 * Application complète : connexion -> application (rendez-vous + patients).
 * Les fichiers de l'espace rendez-vous (Main, MainController, ...) ne sont pas modifiés.
 */
public class MediGestApp extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) {
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        scene = new Scene(new StackPane(), Math.min(1280, screen.getWidth()), Math.min(780, screen.getHeight()));
        scene.getStylesheets().add(MediGestApp.class.getResource("/css/style.css").toExternalForm());
        scene.getStylesheets().add(MediGestApp.class.getResource("/css/patients.css").toExternalForm());
        stage.getIcons().add(new Image(MediGestApp.class.getResourceAsStream("/img/icon.png")));
        stage.setTitle("MediGest");
        stage.setScene(scene);
        stage.setMinWidth(Math.min(900, screen.getWidth()));
        stage.setMinHeight(Math.min(560, screen.getHeight()));
        stage.setMaximized(true);
        showLogin();
        stage.show();
    }

    public static void showLogin() {
        Session.clear();
        scene.setRoot(load("/view/patients/Login.fxml"));
    }

    public static void showMain(Utilisateur u) {
        Session.set(u);
        Parent root = load("/view/Main.fxml");   // l'application existante, telle quelle
        PatientsNav.install(root);               // + page Patients et déconnexion
        scene.setRoot(root);
    }

    private static Parent load(String fxml) {
        try {
            return FXMLLoader.load(MediGestApp.class.getResource(fxml));
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger " + fxml, e);
        }
    }

    public static void main(String[] args) { launch(args); }
}

package medigest;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(Main.class.getResource("/view/Main.fxml"));
        // taille adaptée à l'écran (barre de titre toujours visible) + ouverture en plein écran
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double w = Math.min(1280, screen.getWidth());
        double h = Math.min(780, screen.getHeight());
        Scene scene = new Scene(root, w, h);
        scene.getStylesheets().add(Main.class.getResource("/css/style.css").toExternalForm());
        stage.getIcons().add(new Image(Main.class.getResourceAsStream("/img/icon.png")));
        stage.setTitle("MediGest");
        stage.setScene(scene);
        stage.setMinWidth(Math.min(900, screen.getWidth()));
        stage.setMinHeight(Math.min(560, screen.getHeight()));
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) { launch(args); }
}

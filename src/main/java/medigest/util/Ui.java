package medigest.util;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import medigest.model.Statut;

/** Petites méthodes utilitaires d'interface, partagées par tous les écrans (messages, erreurs de formulaire, badge). */
public final class Ui {
    private Ui() {}

    /** Affiche une boîte de dialogue d'erreur (runLater = exécuté sur le thread de l'interface JavaFX). */
    public static void error(String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
            a.setTitle("MediGest");
            a.setHeaderText(null);
            a.show();
        });
    }

    /** Boîte de confirmation "Retour / [okText]". Renvoie true seulement si l'utilisateur clique sur okText. */
    public static boolean confirm(String msg, String okText) {
        ButtonType retour = new ButtonType("Retour", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, retour, ok);
        a.setTitle("MediGest");
        a.setHeaderText(null);
        return a.showAndWait().filter(b -> b == ok).isPresent();
    }

    /** Affiche ou cache un composant. managed=false : un composant caché ne prend plus de place à l'écran. */
    public static void setShown(Node n, boolean shown) {
        n.setVisible(shown);
        n.setManaged(shown);
    }

    /** Affiche un message d'erreur sous un champ et met le contour du champ en rouge. */
    public static void showError(Label label, Control field, String msg) {
        label.setText(msg);
        setShown(label, true);
        if (!field.getStyleClass().contains("error-field")) field.getStyleClass().add("error-field");
    }

    /** Efface le message d'erreur d'un champ et retire le contour rouge. */
    public static void clearError(Label label, Control field) {
        setShown(label, false);
        field.getStyleClass().remove("error-field");
    }

    /** Crée le badge coloré d'un statut (Confirmé, En attente...). La couleur vient de la classe CSS du statut. */
    public static Label badge(Statut s) {
        Label l = new Label(s.toString());
        l.getStyleClass().addAll("badge", s.css());
        return l;
    }
}

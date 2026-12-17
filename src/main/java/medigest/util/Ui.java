package medigest.util;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.*;
import medigest.model.Statut;

public final class Ui {
    private Ui() {}

    public static void error(String msg) {
        Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
            a.setTitle("MediGest");
            a.setHeaderText(null);
            a.show();
        });
    }

    public static boolean confirm(String msg, String okText) {
        ButtonType retour = new ButtonType("Retour", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType ok = new ButtonType(okText, ButtonBar.ButtonData.OK_DONE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, retour, ok);
        a.setTitle("MediGest");
        a.setHeaderText(null);
        return a.showAndWait().filter(b -> b == ok).isPresent();
    }

    public static void setShown(Node n, boolean shown) {
        n.setVisible(shown);
        n.setManaged(shown);
    }

    public static void showError(Label label, Control field, String msg) {
        label.setText(msg);
        setShown(label, true);
        if (!field.getStyleClass().contains("error-field")) field.getStyleClass().add("error-field");
    }

    public static void clearError(Label label, Control field) {
        setShown(label, false);
        field.getStyleClass().remove("error-field");
    }

    public static Label badge(Statut s) {
        Label l = new Label(s.toString());
        l.getStyleClass().addAll("badge", s.css());
        return l;
    }
}

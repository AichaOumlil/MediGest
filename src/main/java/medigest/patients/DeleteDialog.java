package medigest.patients;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;

/**
 * Boîte « Supprimer ce patient ? » affichée en surimpression (comme la maquette).
 * À ajouter comme dernier enfant d'un StackPane, puis appeler show(...).
 */
public class DeleteDialog extends StackPane {

    private final Label titre = new Label();
    private final Label message = new Label();
    private final Button confirmer = new Button("Oui, supprimer");
    private Runnable action;

    public DeleteDialog() {
        getStyleClass().add("overlay");
        titre.getStyleClass().add("dialog-title");
        message.getStyleClass().add("dialog-text");
        message.setWrapText(true);
        Button retour = new Button("Retour");
        retour.getStyleClass().add("btn-secondary");
        confirmer.getStyleClass().add("btn-danger");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);
        HBox boutons = new HBox(12, espace, retour, confirmer);
        boutons.setAlignment(Pos.CENTER_RIGHT);

        VBox carte = new VBox(14, titre, message, boutons);
        carte.getStyleClass().add("dialog-card");
        carte.setPrefWidth(500);
        carte.setMaxWidth(500);
        carte.setMaxHeight(Region.USE_PREF_SIZE);
        getChildren().add(carte);

        retour.setOnAction(e -> setVisible(false));
        confirmer.setOnAction(e -> {
            setVisible(false);
            if (action != null) action.run();
        });
        setVisible(false);
    }

    /** @param bloque vrai si le patient a des rendez-vous : on explique le refus au lieu de proposer la suppression */
    public void show(PatientFiche p, boolean bloque, Runnable onConfirm) {
        this.action = onConfirm;
        if (bloque) {
            titre.setText("Suppression impossible");
            message.setText(p.getNomComplet() + " a des rendez-vous enregistrés. Pour préserver l'intégrité "
                    + "des données, un patient ayant des rendez-vous ne peut pas être supprimé.");
        } else {
            titre.setText("Supprimer ce patient ?");
            message.setText(p.getNomComplet() + " sera définitivement supprimé. Cette action est irréversible.");
        }
        confirmer.setVisible(!bloque);
        confirmer.setManaged(!bloque);
        setVisible(true);
        toFront();
    }
}

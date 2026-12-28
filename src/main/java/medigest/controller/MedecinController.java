package medigest.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import medigest.dao.MedecinDAO;
import medigest.model.Medecin;
import medigest.util.Ui;

import java.io.IOException;

/** Page "Médecins" : la liste (liée à Medecins.fxml). L'ajout et la modification se font dans un pop-up. */
public class MedecinController {
    @FXML private TableView<Medecin> table;
    @FXML private TableColumn<Medecin, String> colNom, colSpecialite, colTelephone;
    @FXML private TableColumn<Medecin, Void> colActions;

    @FXML
    private void initialize() {
        colNom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomComplet()));
        colSpecialite.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSpecialite()));
        colTelephone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelephone()));

        // boutons Modifier / Supprimer sur chaque ligne
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button modifier = new Button("Modifier");
            private final Button supprimer = new Button("Supprimer");
            private final HBox boutons = new HBox(4, modifier, supprimer);
            {
                modifier.getStyleClass().add("link-btn");
                supprimer.getStyleClass().add("link-btn");
                supprimer.setStyle("-fx-text-fill: #c0392b;");
                modifier.setOnAction(e -> ouvrirPopup(getTableRow().getItem()));
                supprimer.setOnAction(e -> supprimer(getTableRow().getItem()));
            }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                setGraphic(empty ? null : boutons);
            }
        });

        // double-clic sur une ligne = modifier
        table.setRowFactory(tv -> {
            TableRow<Medecin> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) ouvrirPopup(row.getItem());
            });
            return row;
        });

        charger();
    }

    private void charger() {
        try { table.getItems().setAll(MedecinDAO.findAll()); }
        catch (RuntimeException e) { Ui.error("Impossible de charger les médecins.\n" + e.getMessage()); }
    }

    @FXML private void nouveau() { ouvrirPopup(null); }

    /** m = null → ajout ; sinon modification. */
    private void ouvrirPopup(Medecin m) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/MedecinForm.fxml"));
            Parent root = loader.load();
            MedecinFormController c = loader.getController();
            if (m != null) c.setMedecin(m);

            Stage popup = new Stage();
            popup.initOwner(table.getScene().getWindow());
            popup.initModality(Modality.WINDOW_MODAL);
            popup.setTitle("MediGest - Médecin");
            popup.setResizable(false);
            Scene scene = new Scene(root);
            scene.getStylesheets().setAll(table.getScene().getStylesheets());
            popup.setScene(scene);
            popup.showAndWait();
            charger();   // recharge la liste après la fermeture
        } catch (IOException e) {
            throw new RuntimeException("Impossible de charger MedecinForm.fxml", e);
        }
    }

    private void supprimer(Medecin m) {
        try {
            if (MedecinDAO.hasRendezVous(m.getId())) {
                Ui.error("Ce médecin a des rendez-vous : suppression impossible.");
                return;
            }
            if (!Ui.confirm("Supprimer " + m.getNomComplet() + " ?", "Oui, supprimer")) return;
            MedecinDAO.delete(m.getId());
        } catch (RuntimeException e) { Ui.error("Erreur : " + e.getMessage()); return; }
        charger();
    }
}

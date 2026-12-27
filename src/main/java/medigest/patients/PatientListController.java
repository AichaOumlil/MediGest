package medigest.patients;

import javafx.animation.PauseTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;



import medigest.util.Ui;

/** Écran « Patients » : liste, recherche, accès à la fiche / modification / suppression. */
public class PatientListController {

    @FXML private StackPane racine;
    @FXML private Label lblSousTitre;
    @FXML private TextField rechercheField;
    @FXML private TableView<PatientFiche> table;
    @FXML private TableColumn<PatientFiche, String> colNom, colCin, colTel, colDernier;
    @FXML private TableColumn<PatientFiche, Void> colActions;

    private final ObservableList<PatientFiche> patients = FXCollections.observableArrayList();
    private final DeleteDialog dialogue = new DeleteDialog();
    private final PauseTransition delaiRecherche = new PauseTransition(Duration.millis(250));

    @FXML
    private void initialize() {
        colNom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomComplet()));
        colNom.setStyle("-fx-font-weight: bold;");
        colCin.setCellValueFactory(c -> new SimpleStringProperty(Fmt.texte(c.getValue().getCin())));
        colTel.setCellValueFactory(c -> new SimpleStringProperty(Fmt.telephone(c.getValue().getTelephone())));
        colDernier.setCellValueFactory(c -> new SimpleStringProperty(Fmt.date(c.getValue().getDernierRdv())));
        colActions.setCellFactory(col -> new ActionsCell());
        colActions.setSortable(false);

        table.setItems(patients);
        // double-clic sur une ligne = ouvrir la fiche (comme la liste des rendez-vous)
        table.setRowFactory(tv -> {
            TableRow<PatientFiche> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty())
                    PatientsNav.showDetail(row.getItem().getId());
            });
            return row;
        });

        racine.getChildren().add(dialogue);

        delaiRecherche.setOnFinished(e -> charger());
        rechercheField.textProperty().addListener((o, a, b) -> delaiRecherche.playFromStart());
        charger();
    }

    private void charger() {
        try {
            patients.setAll(PatientRepository.search(rechercheField.getText()));
            lblSousTitre.setText(patients.size() + (patients.size() > 1 ? " patients" : " patient"));
        } catch (RuntimeException e) {
            Ui.error("Impossible de charger les patients.\nVérifiez que MySQL est démarré dans XAMPP.\n\n" + e.getMessage());
        }
    }

    @FXML private void onNouveauPatient() { PatientsNav.showForm(null); }

    private void demanderSuppression(PatientFiche p) {
        try {
            boolean bloque = PatientRepository.hasRendezVous(p.getId());
            dialogue.show(p, bloque, () -> supprimer(p));
        } catch (RuntimeException e) {
            Ui.error("Vérification impossible : " + e.getMessage());
        }
    }

    private void supprimer(PatientFiche p) {
        try {
            PatientRepository.delete(p.getId());
            charger();
        } catch (RuntimeException e) {
            Ui.error("Suppression impossible : " + e.getMessage());
        }
    }

    /** Cellule « Voir · Modifier · Supprimer ». */
    private class ActionsCell extends TableCell<PatientFiche, Void> {
        private final HBox boite = new HBox(16);

        ActionsCell() {
            Button voir = lien("Voir", "link-btn");
            Button modifier = lien("Modifier", "link-btn");
            Button supprimer = lien("Supprimer", "link-btn-danger");
            boite.setAlignment(Pos.CENTER_LEFT);
            boite.getChildren().addAll(voir, modifier, supprimer);
            voir.setOnAction(e -> PatientsNav.showDetail(courant().getId()));
            modifier.setOnAction(e -> PatientsNav.showForm(courant()));
            supprimer.setOnAction(e -> demanderSuppression(courant()));
        }

        private PatientFiche courant() { return getTableView().getItems().get(getIndex()); }

        private Button lien(String texte, String style) {
            Button b = new Button(texte);
            b.getStyleClass().add(style);
            return b;
        }

        @Override
        protected void updateItem(Void item, boolean vide) {
            super.updateItem(item, vide);
            setGraphic(vide ? null : boite);
        }
    }
}

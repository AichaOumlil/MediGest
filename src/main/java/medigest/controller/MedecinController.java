package medigest.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import medigest.dao.MedecinDAO;
import medigest.model.Medecin;
import medigest.util.Ui;

/** Page "Médecins" : la liste à gauche, le formulaire à droite (liée à Medecins.fxml). */
public class MedecinController {
    @FXML private TableView<Medecin> table;
    @FXML private TableColumn<Medecin, String> colNom, colSpecialite, colTelephone;
    @FXML private TextField tfNom, tfPrenom, tfSpecialite, tfTelephone;
    @FXML private Button btnSupprimer;

    private Medecin selection;   // null = nouveau médecin

    @FXML
    private void initialize() {
        colNom.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNomComplet()));
        colSpecialite.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSpecialite()));
        colTelephone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelephone()));
        // clic sur une ligne → le formulaire se remplit
        table.getSelectionModel().selectedItemProperty().addListener((o, a, m) -> remplir(m));
        charger();
        remplir(null);
    }

    private void charger() {
        try { table.getItems().setAll(MedecinDAO.findAll()); }
        catch (RuntimeException e) { Ui.error("Impossible de charger les médecins.\n" + e.getMessage()); }
    }

    private void remplir(Medecin m) {
        selection = m;
        tfNom.setText(m == null ? "" : m.getNom());
        tfPrenom.setText(m == null ? "" : m.getPrenom());
        tfSpecialite.setText(m == null ? "" : m.getSpecialite());
        tfTelephone.setText(m == null ? "" : m.getTelephone());
        btnSupprimer.setDisable(m == null);
    }

    @FXML private void nouveau() { table.getSelectionModel().clearSelection(); remplir(null); }

    @FXML
    private void enregistrer() {
        String nom = tfNom.getText().trim(), prenom = tfPrenom.getText().trim(), spec = tfSpecialite.getText().trim();
        if (nom.isEmpty() || prenom.isEmpty() || spec.isEmpty()) {
            Ui.error("Nom, prénom et spécialité sont obligatoires.");
            return;
        }
        try {
            String tel = tfTelephone.getText() == null ? "" : tfTelephone.getText().trim();
            MedecinDAO.save(new Medecin(selection == null ? 0 : selection.getId(), nom, prenom, spec, tel));
        } catch (RuntimeException e) { Ui.error("Erreur : " + e.getMessage()); return; }
        charger();
        nouveau();
    }

    @FXML
    private void supprimer() {
        if (selection == null) return;
        try {
            if (MedecinDAO.hasRendezVous(selection.getId())) {
                Ui.error("Ce médecin a des rendez-vous : suppression impossible.");
                return;
            }
            if (!Ui.confirm("Supprimer " + selection.getNomComplet() + " ?", "Oui, supprimer")) return;
            MedecinDAO.delete(selection.getId());
        } catch (RuntimeException e) { Ui.error("Erreur : " + e.getMessage()); return; }
        charger();
        nouveau();
    }
}

package medigest.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import medigest.dao.MedecinDAO;
import medigest.model.Medecin;
import medigest.util.Ui;

/** Pop-up d'ajout et de modification d'un médecin (liée à MedecinForm.fxml). */
public class MedecinFormController {
    @FXML private Label lblTitre;
    @FXML private TextField tfNom, tfPrenom, tfSpecialite, tfTelephone;

    private Medecin editing;   // null = nouveau médecin

    /** Mode modification : remplit les champs avec le médecin choisi. */
    public void setMedecin(Medecin m) {
        editing = m;
        lblTitre.setText("Modifier le médecin");
        tfNom.setText(m.getNom());
        tfPrenom.setText(m.getPrenom());
        tfSpecialite.setText(m.getSpecialite());
        tfTelephone.setText(m.getTelephone());
    }

    @FXML
    private void enregistrer() {
        String nom = texte(tfNom), prenom = texte(tfPrenom), spec = texte(tfSpecialite);
        if (nom.isEmpty() || prenom.isEmpty() || spec.isEmpty()) {
            Ui.error("Nom, prénom et spécialité sont obligatoires.");
            return;
        }
        try {
            MedecinDAO.save(new Medecin(editing == null ? 0 : editing.getId(), nom, prenom, spec, texte(tfTelephone)));
        } catch (RuntimeException e) { Ui.error("Erreur : " + e.getMessage()); return; }
        annuler();   // succès : on ferme le pop-up
    }

    @FXML private void annuler() { lblTitre.getScene().getWindow().hide(); }

    private String texte(TextField tf) { return tf.getText() == null ? "" : tf.getText().trim(); }
}

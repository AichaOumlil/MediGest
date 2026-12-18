package medigest.patients;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import medigest.MediGestApp;
import medigest.util.Ui;

public class LoginController {

    @FXML private TextField identifiantField;
    @FXML private PasswordField motDePasseField;
    @FXML private Label erreurLabel;

    @FXML
    private void onConnexion() {
        String id = identifiantField.getText().trim();
        String mdp = motDePasseField.getText();
        if (id.isEmpty() || mdp.isEmpty()) {
            erreur("Veuillez saisir l'identifiant et le mot de passe.");
            return;
        }
        try {
            Utilisateur u = UtilisateurDAO.authentifier(id, mdp);
            if (u == null) erreur("Identifiant ou mot de passe incorrect.");
            else MediGestApp.showMain(u);
        } catch (RuntimeException e) {
            erreur("Connexion à MySQL impossible. Vérifiez que MySQL est démarré dans XAMPP et que la base "
                    + "« medigest » est importée.\n" + e.getMessage());
        }
    }

    private void erreur(String msg) {
        erreurLabel.setText(msg);
        Ui.setShown(erreurLabel, true);
    }
}

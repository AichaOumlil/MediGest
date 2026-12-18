package medigest.patients;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;


import medigest.util.Ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

/** Formulaire « Nouveau patient » / « Modifier le patient » (même écran). */
public class PatientFormController {

    private static final DateTimeFormatter SAISIE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern TEL = Pattern.compile("^0[5-7]\\d{8}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern CIN = Pattern.compile("^[A-Z]{1,2}\\d{5,6}$");

    @FXML private Label titreLabel, errGlobal;
    @FXML private TextField nomField, prenomField, naissanceField, telephoneField, emailField, adresseField, cinField;
    @FXML private ComboBox<Sexe> sexeCombo;
    @FXML private Label nomErr, prenomErr, naissanceErr, telephoneErr, emailErr, cinErr;

    private PatientFiche patient;          // null = création

    @FXML
    private void initialize() {
        sexeCombo.setItems(FXCollections.observableArrayList(Sexe.values()));
        sexeCombo.setValue(Sexe.FEMININ);
        effacerErreurs();
    }

    /** @param p patient à modifier, ou null pour une création */
    public void init(PatientFiche p) {
        this.patient = p;
        if (p == null) {
            titreLabel.setText("Nouveau patient");
            return;
        }
        titreLabel.setText("Modifier le patient");
        nomField.setText(p.getNom());
        prenomField.setText(p.getPrenom());
        naissanceField.setText(p.getDateNaissance() == null ? "" : SAISIE.format(p.getDateNaissance()));
        if (p.getSexe() != null) sexeCombo.setValue(p.getSexe());
        telephoneField.setText(p.getTelephone() == null ? "" : Fmt.telephone(p.getTelephone()));
        emailField.setText(p.getEmail() == null ? "" : p.getEmail());
        adresseField.setText(p.getAdresse() == null ? "" : p.getAdresse());
        cinField.setText(p.getCin() == null ? "" : p.getCin());
    }

    @FXML
    private void onAnnuler() {
        if (patient == null) PatientsNav.showList();
        else PatientsNav.showDetail(patient.getId());
    }

    @FXML
    private void onEnregistrer() {
        if (!valider()) return;
        PatientFiche p = patient == null ? new PatientFiche() : patient;
        p.setNom(nomField.getText().trim());
        p.setPrenom(prenomField.getText().trim());
        p.setDateNaissance(LocalDate.parse(naissanceField.getText().trim(), SAISIE));
        p.setSexe(sexeCombo.getValue());
        p.setTelephone(telephoneField.getText().replaceAll("[\\s.\\-]", ""));
        p.setEmail(emailField.getText().trim());
        p.setAdresse(adresseField.getText().trim().isEmpty() ? null : adresseField.getText().trim());
        p.setCin(cinField.getText().trim().toUpperCase());
        try {
            if (patient == null) {
                PatientRepository.insert(p);
                PatientsNav.showList();
            } else {
                PatientRepository.update(p);
                PatientsNav.showDetail(p.getId());
            }
        } catch (RuntimeException e) {
            errGlobal.setText("Erreur base de données : " + e.getMessage());
            Ui.setShown(errGlobal, true);
        }
    }

    // ------------------------------------------------------------ Validation

    private boolean valider() {
        effacerErreurs();
        boolean ok = true;

        if (nomField.getText().isBlank()) ok = erreur(nomErr, nomField, "Le nom est obligatoire.");
        if (prenomField.getText().isBlank()) ok = erreur(prenomErr, prenomField, "Le prénom est obligatoire.");

        String naiss = naissanceField.getText().trim();
        if (naiss.isEmpty()) {
            ok = erreur(naissanceErr, naissanceField, "La date de naissance est obligatoire.");
        } else {
            try {
                LocalDate d = LocalDate.parse(naiss, SAISIE);
                if (!d.isBefore(LocalDate.now()) || d.getYear() < 1900)
                    ok = erreur(naissanceErr, naissanceField, "Date de naissance invalide.");
            } catch (DateTimeParseException e) {
                ok = erreur(naissanceErr, naissanceField, "Format attendu : jj/mm/aaaa.");
            }
        }

        String tel = telephoneField.getText().replaceAll("[\\s.\\-]", "");
        if (tel.isEmpty()) ok = erreur(telephoneErr, telephoneField, "Le téléphone est obligatoire.");
        else if (!TEL.matcher(tel).matches()) ok = erreur(telephoneErr, telephoneField, "Téléphone invalide (ex. 06 12 34 56 78).");

        String mail = emailField.getText().trim();
        if (mail.isEmpty()) ok = erreur(emailErr, emailField, "L'e-mail est obligatoire.");
        else if (!EMAIL.matcher(mail).matches()) ok = erreur(emailErr, emailField, "E-mail invalide.");

        String cin = cinField.getText().trim().toUpperCase();
        if (cin.isEmpty()) {
            ok = erreur(cinErr, cinField, "Le CIN est obligatoire.");
        } else if (!CIN.matcher(cin).matches()) {
            ok = erreur(cinErr, cinField, "CIN invalide (ex. AB123456).");
        } else {
            try {
                if (PatientRepository.cinExists(cin, patient == null ? 0 : patient.getId()))
                    ok = erreur(cinErr, cinField, "Ce CIN est déjà enregistré.");
            } catch (RuntimeException e) {
                errGlobal.setText("Erreur base de données : " + e.getMessage());
                Ui.setShown(errGlobal, true);
                ok = false;
            }
        }
        return ok;
    }

    private boolean erreur(Label label, Control champ, String message) {
        Ui.showError(label, champ, message);
        return false;
    }

    private void effacerErreurs() {
        Ui.setShown(errGlobal, false);
        Ui.clearError(nomErr, nomField);
        Ui.clearError(prenomErr, prenomField);
        Ui.clearError(naissanceErr, naissanceField);
        Ui.clearError(telephoneErr, telephoneField);
        Ui.clearError(emailErr, emailField);
        Ui.clearError(cinErr, cinField);
    }
}

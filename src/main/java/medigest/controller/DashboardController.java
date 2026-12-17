package medigest.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import medigest.dao.PatientDAO;
import medigest.dao.RendezVousDAO;
import medigest.model.RendezVous;
import medigest.util.Ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class DashboardController {

    @FXML private Label lblPatients, lblAujourdhui, lblEnAttente;
    @FXML private VBox listeRdv;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.FRENCH);

    @FXML
    private void initialize() {
        try {
            lblPatients.setText(String.valueOf(PatientDAO.count()));
            lblAujourdhui.setText(String.valueOf(RendezVousDAO.countByDate(LocalDate.now())));
            lblEnAttente.setText(String.valueOf(RendezVousDAO.countEnAttente()));

            List<RendezVous> next = RendezVousDAO.findUpcoming(5);
            if (next.isEmpty()) {
                Label none = new Label("Aucun rendez-vous à venir.");
                none.getStyleClass().add("subtitle");
                listeRdv.getChildren().add(none);
            }
            for (RendezVous r : next) listeRdv.getChildren().add(row(r));
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\nVérifiez que MySQL est démarré dans XAMPP.\n\n" + e.getMessage());
        }
    }

    private HBox row(RendezVous r) {
        Label name = new Label(r.getPatient().getNomComplet());
        name.getStyleClass().add("row-name");
        name.setPrefWidth(220);

        Label when = new Label(dayLabel(r.getDate()) + " · " + r.getHeure());
        when.setPrefWidth(170);

        Label doc = new Label(r.getMedecin().toString());
        doc.setPrefWidth(160);

        Region sp = new Region();
        HBox.setHgrow(sp, javafx.scene.layout.Priority.ALWAYS);

        HBox row = new HBox(12, name, when, doc, sp, Ui.badge(r.getStatut()));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("appt-row");
        row.setOnMouseClicked(e -> MainController.get().showForm(r, null));
        return row;
    }

    private String dayLabel(LocalDate d) {
        LocalDate today = LocalDate.now();
        if (d.equals(today)) return "Aujourd'hui";
        if (d.equals(today.plusDays(1))) return "Demain";
        return d.format(DATE_FMT);
    }
}

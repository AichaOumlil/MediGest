package medigest.controller;

import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import medigest.dao.RendezVousDAO;
import medigest.model.RendezVous;
import medigest.model.Statut;
import medigest.util.Ui;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class RdvListController {

    @FXML private Label lblSousTitre;
    @FXML private TextField searchField;
    @FXML private ToggleGroup filtreGroup;
    @FXML private ToggleButton btnTous, btnAujourdhui, btnSemaine;
    @FXML private TableView<RendezVous> table;
    @FXML private TableColumn<RendezVous, String> colPatient, colDate, colMedecin;
    @FXML private TableColumn<RendezVous, Statut> colStatut;
    @FXML private TableColumn<RendezVous, Void> colActions;

    private final ObservableList<RendezVous> all = FXCollections.observableArrayList();
    private FilteredList<RendezVous> filtered;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.FRENCH);

    @FXML
    private void initialize() {
        // colonnes
        colPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatient().getNomComplet()));
        colPatient.setStyle("-fx-font-weight: bold;");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDate().format(DATE_FMT) + " · " + c.getValue().getHeure()));
        colMedecin.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getMedecin().toString()));
        colStatut.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatut()));
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Statut s, boolean empty) {
                super.updateItem(s, empty);
                setText(null);
                setGraphic(empty || s == null ? null : Ui.badge(s));
            }
        });
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Modifier");
            { btn.getStyleClass().add("link-btn"); }
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                btn.setOnAction(e -> MainController.get().showForm(getTableRow().getItem(), null));
                setGraphic(btn);
            }
        });
        table.setRowFactory(tv -> {
            TableRow<RendezVous> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) MainController.get().showForm(row.getItem(), null);
            });
            return row;
        });

        // données
        filtered = new FilteredList<>(all, r -> true);
        table.setItems(filtered);
        try {
            all.setAll(RendezVousDAO.findAll());
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\nVérifiez que MySQL est démarré dans XAMPP et que la base "
                    + "« medigest » est importée.\n\n" + e.getMessage());
        }
        updateSousTitre();

        // filtres
        searchField.textProperty().addListener((o, a, b) -> applyFilter());
        filtreGroup.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);   // toujours un filtre actif
            else applyFilter();
        });
    }

    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        LocalDate today = LocalDate.now();
        LocalDate start = today.with(DayOfWeek.MONDAY), end = start.plusDays(6);
        filtered.setPredicate(r -> {
            boolean nom = r.getPatient().getNomComplet().toLowerCase().contains(q);
            boolean periode = true;
            if (btnAujourdhui.isSelected()) periode = r.getDate().equals(today);
            else if (btnSemaine.isSelected()) periode = !r.getDate().isBefore(start) && !r.getDate().isAfter(end);
            return nom && periode;
        });
    }

    private void updateSousTitre() {
        LocalDate start = LocalDate.now().with(DayOfWeek.MONDAY), end = start.plusDays(6);
        long n = all.stream().filter(r -> !r.getDate().isBefore(start) && !r.getDate().isAfter(end)).count();
        lblSousTitre.setText(n + " rendez-vous prévus cette semaine");
    }

    @FXML private void nouveau() { MainController.get().showForm(null, null); }
    @FXML private void ouvrirCalendrier() { MainController.get().showCalendrier(); }
}

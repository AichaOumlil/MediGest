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

/**
 * Contrôleur de la page "Rendez-vous" en mode LISTE (liée à RdvList.fxml).
 *
 * La page affiche un tableau de tous les rendez-vous avec :
 *   - une barre de recherche (par nom de patient) ;
 *   - 3 filtres : Tous / Aujourd'hui / Cette semaine ;
 *   - un bouton "Modifier" sur chaque ligne (ou double-clic sur la ligne).
 */
public class RdvListController {

    // ---- composants du fichier RdvList.fxml (reliés par leur fx:id) ----
    @FXML private Label lblSousTitre;                                   // "X rendez-vous prévus cette semaine"
    @FXML private TextField searchField;                                // champ de recherche
    @FXML private ToggleGroup filtreGroup;                              // groupe des 3 boutons de filtre (un seul actif à la fois)
    @FXML private ToggleButton btnTous, btnAujourdhui, btnSemaine;      // les 3 boutons de filtre
    @FXML private TableView<RendezVous> table;                          // le tableau
    @FXML private TableColumn<RendezVous, String> colPatient, colDate;  // colonnes de texte
    @FXML private TableColumn<RendezVous, Statut> colStatut;            // colonne du badge de statut
    @FXML private TableColumn<RendezVous, Void> colActions;             // colonne du bouton "Modifier" (pas de donnée associée → Void)

    // "all" contient TOUS les RDV chargés depuis la base.
    // "filtered" est une "vue" de all : elle n'affiche que les lignes qui passent le filtre.
    // Quand on change le filtre, le tableau se met à jour tout seul.
    private final ObservableList<RendezVous> all = FXCollections.observableArrayList();
    private FilteredList<RendezVous> filtered;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.FRENCH);

    @FXML
    private void initialize() {
        // ================= 1) définir ce que chaque colonne affiche =================
        // setCellValueFactory : "pour chaque RDV, quelle valeur mettre dans cette colonne ?"
        colPatient.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPatient().getNomComplet()));
        colPatient.setStyle("-fx-font-weight: bold;");
        colDate.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDate().format(DATE_FMT) + " · " + c.getValue().getHeure()));
        colStatut.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getStatut()));

        // setCellFactory : "comment dessiner la cellule ?" → ici on affiche un badge coloré au lieu du texte brut
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Statut s, boolean empty) {
                super.updateItem(s, empty);
                setText(null);
                setGraphic(empty || s == null ? null : Ui.badge(s));
            }
        });

        // colonne Actions : un bouton "Modifier" dans chaque ligne
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Modifier");
            { btn.getStyleClass().add("link-btn"); }   // bloc d'initialisation : style du bouton
            @Override protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }   // ligne vide → pas de bouton
                // getTableRow().getItem() = le RDV de la ligne où se trouve le bouton
                btn.setOnAction(e -> MainController.get().showForm(getTableRow().getItem(), null));
                setGraphic(btn);
            }
        });

        // double-clic sur une ligne = ouvrir le formulaire de modification
        table.setRowFactory(tv -> {
            TableRow<RendezVous> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) MainController.get().showForm(row.getItem(), null);
            });
            return row;
        });

        // ================= 2) charger les données depuis MySQL =================
        filtered = new FilteredList<>(all, r -> true);   // au départ : aucun filtre (tout passe)
        table.setItems(filtered);                        // le tableau affiche la liste filtrée
        try {
            all.setAll(RendezVousDAO.findAll());
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\nVérifiez que MySQL est démarré dans XAMPP et que la base "
                    + "« medigest » est importée.\n\n" + e.getMessage());
        }
        updateSousTitre();

        // ================= 3) réagir aux filtres =================
        // listener = "quand le texte change, relance le filtre"
        searchField.textProperty().addListener((o, a, b) -> applyFilter());
        filtreGroup.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);   // empêche de tout désélectionner : un filtre reste toujours actif
            else applyFilter();
        });
    }

    /** Recalcule quels rendez-vous sont visibles (recherche par nom + période choisie). */
    private void applyFilter() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        LocalDate today = LocalDate.now();
        // semaine courante : du lundi au dimanche
        LocalDate start = today.with(DayOfWeek.MONDAY), end = start.plusDays(6);
        // le "predicate" est une règle : pour chaque RDV r, renvoie true pour le garder, false pour le cacher
        filtered.setPredicate(r -> {
            boolean nom = r.getPatient().getNomComplet().toLowerCase().contains(q);   // le nom contient le texte tapé ?
            boolean periode = true;                                                    // "Tous" : toutes les dates
            if (btnAujourdhui.isSelected()) periode = r.getDate().equals(today);
            else if (btnSemaine.isSelected()) periode = !r.getDate().isBefore(start) && !r.getDate().isAfter(end);
            return nom && periode;   // il faut respecter les DEUX conditions
        });
    }

    /** Met à jour le texte sous le titre : "N rendez-vous prévus cette semaine". */
    private void updateSousTitre() {
        LocalDate start = LocalDate.now().with(DayOfWeek.MONDAY), end = start.plusDays(6);
        long n = all.stream().filter(r -> !r.getDate().isBefore(start) && !r.getDate().isAfter(end)).count();
        lblSousTitre.setText(n + " rendez-vous prévus cette semaine");
    }

    // ---- actions des boutons (appelées depuis le .fxml avec onAction="#nom") ----
    @FXML private void nouveau() { MainController.get().showForm(null, null); }   // null = nouveau RDV (pas de modification)
    @FXML private void ouvrirCalendrier() { MainController.get().showCalendrier(); }
}

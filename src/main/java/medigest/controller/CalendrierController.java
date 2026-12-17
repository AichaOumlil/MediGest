package medigest.controller;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import medigest.dao.RendezVousDAO;
import medigest.model.RendezVous;
import medigest.util.Ui;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

public class CalendrierController {

    private enum Mode { MOIS, SEMAINE, JOUR }

    @FXML private ToggleGroup modeGroup;
    @FXML private ToggleButton btnMois, btnSemaine, btnJour;
    @FXML private Label lblPeriode, lblJourTitre, lblJourCount;
    @FXML private TextField tfAller;
    @FXML private ScrollPane vue;
    @FXML private VBox listeJour;

    private static final String[] JOURS = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
    private static final String[] JOURS_LONG = {"Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"};
    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // static : l'état du calendrier est conservé quand on revient du formulaire
    private static Mode mode = Mode.MOIS;
    private static LocalDate ref = LocalDate.now();        // période affichée
    private static LocalDate selected = LocalDate.now();   // jour sélectionné
    private Map<LocalDate, List<RendezVous>> data = new HashMap<>();

    @FXML
    private void initialize() {
        (mode == Mode.MOIS ? btnMois : mode == Mode.SEMAINE ? btnSemaine : btnJour).setSelected(true);
        modeGroup.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) { a.setSelected(true); return; }
            mode = b == btnMois ? Mode.MOIS : b == btnSemaine ? Mode.SEMAINE : Mode.JOUR;
            if (mode == Mode.JOUR) ref = selected;
            refresh();
        });
        refresh();
    }

    // ---------- actions ----------
    @FXML private void precedent() { move(-1); }
    @FXML private void suivant()   { move(1); }

    private void move(int n) {
        switch (mode) {
            case MOIS -> ref = ref.plusMonths(n);
            case SEMAINE -> ref = ref.plusWeeks(n);
            case JOUR -> { ref = ref.plusDays(n); selected = ref; }
        }
        refresh();
    }

    @FXML private void aujourdhui() { ref = LocalDate.now(); selected = ref; refresh(); }

    @FXML
    private void aller() {
        try {
            LocalDate d = LocalDate.parse(tfAller.getText().trim(), FR);
            ref = d; selected = d;
            tfAller.getStyleClass().remove("error-field");
            tfAller.clear();
            refresh();
        } catch (Exception e) {
            if (!tfAller.getStyleClass().contains("error-field")) tfAller.getStyleClass().add("error-field");
        }
    }

    @FXML private void nouveau()      { MainController.get().showForm(null, selected); }
    @FXML private void versListe()    { MainController.get().showRdvList(); }

    // ---------- rendu ----------
    private void refresh() {
        try {
            switch (mode) {
                case MOIS -> drawMonth();
                case SEMAINE -> drawWeek();
                case JOUR -> drawDay();
            }
            drawSide();
        } catch (RuntimeException e) {
            Ui.error("Connexion à MySQL impossible.\n" + e.getMessage());
        }
    }

    private void load(LocalDate from, LocalDate to) {
        data = new HashMap<>();
        for (RendezVous r : RendezVousDAO.findBetween(from, to))
            data.computeIfAbsent(r.getDate(), k -> new ArrayList<>()).add(r);
    }

    // ----- MOIS -----
    private LocalDate monthStart(YearMonth ym) {
        LocalDate f = ym.atDay(1);
        return f.getDayOfWeek() == DayOfWeek.SUNDAY ? f.plusDays(1)
                : f.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void drawMonth() {
        YearMonth ym = YearMonth.from(ref);
        LocalDate start = monthStart(ym);
        int rows = 0;
        while (rows < 6 && !start.plusWeeks(rows).isAfter(ym.atEndOfMonth())) rows++;
        load(start, start.plusWeeks(rows).minusDays(1));

        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8);
        g.setPadding(new Insets(0, 4, 4, 0));
        for (int c = 0; c < 6; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 6);
            cc.setHgrow(Priority.ALWAYS);
            g.getColumnConstraints().add(cc);
            Label h = new Label(JOURS[c]);
            h.getStyleClass().add("col-head");
            g.add(h, c, 0);
        }
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < 6; c++)
                g.add(monthCell(start.plusDays(7L * r + c), ym), c, r + 1);

        vue.setContent(g);
        lblPeriode.setText(cap(ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.FRENCH))));
    }

    private Node monthCell(LocalDate d, YearMonth ym) {
        VBox cell = new VBox(4);
        cell.getStyleClass().add("day-cell");
        cell.setMinHeight(96);
        cell.setPadding(new Insets(8));
        if (d.equals(selected)) cell.getStyleClass().add("day-selected");

        Label num = new Label(String.valueOf(d.getDayOfMonth()));
        num.getStyleClass().add("day-num");
        if (d.equals(LocalDate.now())) num.getStyleClass().add("today-circle");
        if (!YearMonth.from(d).equals(ym)) num.getStyleClass().add("other-month");
        cell.getChildren().add(num);

        List<RendezVous> list = data.getOrDefault(d, List.of());
        int max = 3;
        for (int i = 0; i < Math.min(max, list.size()); i++) cell.getChildren().add(chip(list.get(i)));
        if (list.size() > max) {
            Label more = new Label("+" + (list.size() - max) + " de plus");
            more.getStyleClass().add("row-sub");
            cell.getChildren().add(more);
        }
        cell.setOnMouseClicked(e -> { selected = d; refresh(); });
        return cell;
    }

    private Label chip(RendezVous r) {
        Label l = new Label(r.shortLabel());
        l.getStyleClass().addAll("chip", r.getStatut().css());
        l.setMaxWidth(Double.MAX_VALUE);
        l.setTextOverrun(OverrunStyle.ELLIPSIS);
        return l;
    }

    // ----- SEMAINE -----
    private void drawWeek() {
        LocalDate start = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        load(start, start.plusDays(5));

        HBox box = new HBox(10);
        box.setPadding(new Insets(0, 4, 4, 0));
        for (int i = 0; i < 6; i++) {
            LocalDate d = start.plusDays(i);
            VBox col = new VBox(6);
            col.getStyleClass().add("day-cell");
            col.setPadding(new Insets(10));
            col.setMinHeight(380);
            col.setPrefWidth(1);
            col.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(col, Priority.ALWAYS);
            if (d.equals(selected)) col.getStyleClass().add("day-selected");

            Label head = new Label(JOURS[i] + " " + d.getDayOfMonth());
            head.getStyleClass().add("week-head");
            head.setMaxWidth(Double.MAX_VALUE);
            if (d.equals(LocalDate.now())) head.getStyleClass().add("week-head-today");
            col.getChildren().add(head);

            List<RendezVous> list = data.getOrDefault(d, List.of());
            if (list.isEmpty()) {
                Label none = new Label("Aucun rendez-vous");
                none.getStyleClass().add("row-sub");
                col.getChildren().add(none);
            }
            for (RendezVous r : list) col.getChildren().add(chip(r));
            col.setOnMouseClicked(e -> { selected = d; refresh(); });
            box.getChildren().add(col);
        }
        vue.setContent(box);
        LocalDate end = start.plusDays(5);
        lblPeriode.setText(start.getDayOfMonth() + " – " + end.getDayOfMonth() + " "
                + end.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)));
    }

    // ----- JOUR -----
    private void drawDay() {
        load(ref, ref);
        VBox box = new VBox(8);
        box.getStyleClass().add("card");
        List<RendezVous> list = data.getOrDefault(ref, List.of());
        if (list.isEmpty()) {
            Label none = new Label("Aucun rendez-vous ce jour.");
            none.getStyleClass().add("subtitle");
            box.getChildren().add(none);
        }
        for (RendezVous r : list) box.getChildren().add(row(r));
        vue.setContent(box);
        lblPeriode.setText(longDate(ref));
    }

    // ----- panneau droit -----
    private void drawSide() {
        List<RendezVous> list = RendezVousDAO.findBetween(selected, selected);
        lblJourTitre.setText(longDate(selected));
        lblJourCount.setText(list.isEmpty() ? "Aucun rendez-vous"
                : list.size() + (list.size() > 1 ? " rendez-vous" : " rendez-vous"));
        listeJour.getChildren().clear();
        for (RendezVous r : list) listeJour.getChildren().add(row(r));
    }

    private Node row(RendezVous r) {
        Label time = new Label(r.getHeure().toString());
        time.getStyleClass().add("row-time");
        Label name = new Label(r.getPatient().getNomComplet());
        name.getStyleClass().add("row-name");
        Label doc = new Label(r.getMedecin().toString());
        doc.getStyleClass().add("row-sub");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(12, time, new VBox(2, name, doc), sp, Ui.badge(r.getStatut()));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("appt-row");
        row.setOnMouseClicked(e -> MainController.get().showForm(r, null));
        return row;
    }

    // ---------- utils ----------
    private String longDate(LocalDate d) {
        return JOURS_LONG[d.getDayOfWeek().getValue() - 1] + " " + d.getDayOfMonth() + " "
                + d.format(DateTimeFormatter.ofPattern("MMMM", Locale.FRENCH));
    }

    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}

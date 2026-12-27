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

/**
 * Contrôleur de la page "Rendez-vous" en mode CALENDRIER (liée à Calendrier.fxml).
 *
 * 3 modes d'affichage (boutons Mois / Semaine / Jour) :
 *   - MOIS    : grille de cases, une par jour (Lundi → Samedi) ;
 *   - SEMAINE : 6 colonnes (une par jour) avec les RDV de chaque jour ;
 *   - JOUR    : la liste des RDV d'un seul jour.
 * À droite, un panneau affiche toujours les RDV du jour sélectionné ("selected").
 *
 * Fonctionnement général : à chaque action (précédent, suivant, changement de mode...)
 * on appelle refresh(), qui RE-DESSINE tout l'affichage à partir de la base de données.
 */
public class CalendrierController {

    // les 3 modes possibles (enum = liste fermée de valeurs)
    private enum Mode { MOIS, SEMAINE, JOUR }

    // ---- composants du fichier Calendrier.fxml (reliés par leur fx:id) ----
    @FXML private ToggleGroup modeGroup;                          // groupe des boutons Mois/Semaine/Jour
    @FXML private ToggleButton btnMois, btnSemaine, btnJour;
    @FXML private Label lblPeriode, lblJourTitre, lblJourCount;   // lblPeriode = "Décembre 2026" ; les 2 autres = titre du panneau de droite
    @FXML private TextField tfAller;                              // champ "Aller à une date"
    @FXML private ScrollPane vue;                                 // zone centrale : on y met la grille du mois / des colonnes / la liste
    @FXML private VBox listeJour;                                 // liste des RDV dans le panneau de droite

    private static final String[] JOURS = {"Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"};
    private static final String[] JOURS_LONG = {"Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche"};
    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // "static" = ces variables survivent quand on quitte la page et qu'on revient (ex : après le formulaire).
    // Sans static, le calendrier reviendrait au mois actuel à chaque fois.
    private static Mode mode = Mode.MOIS;
    private static LocalDate ref = LocalDate.now();        // période affichée (le mois/la semaine/le jour qui contient cette date)
    private static LocalDate selected = LocalDate.now();   // jour sélectionné (surligné, détaillé à droite)

    // RDV de la période affichée, rangés par date : date → liste des RDV de ce jour
    private Map<LocalDate, List<RendezVous>> data = new HashMap<>();

    /** Appelée au chargement de la page : active le bon bouton de mode puis dessine le calendrier. */
    @FXML
    private void initialize() {
        // coche le bouton qui correspond au mode mémorisé
        (mode == Mode.MOIS ? btnMois : mode == Mode.SEMAINE ? btnSemaine : btnJour).setSelected(true);
        // quand on clique sur un autre bouton de mode → on change de mode et on redessine
        modeGroup.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) { a.setSelected(true); return; }   // empêche de tout décocher
            mode = b == btnMois ? Mode.MOIS : b == btnSemaine ? Mode.SEMAINE : Mode.JOUR;
            if (mode == Mode.JOUR) ref = selected;            // en mode Jour, on affiche le jour sélectionné
            refresh();
        });
        refresh();
    }

    // =====================================================================
    //                         ACTIONS (boutons)
    // =====================================================================
    @FXML private void precedent() { move(-1); }   // bouton ‹
    @FXML private void suivant()   { move(1); }    // bouton ›

    /** Avance (n = 1) ou recule (n = -1) d'un mois / d'une semaine / d'un jour selon le mode. */
    private void move(int n) {
        switch (mode) {
            case MOIS -> ref = ref.plusMonths(n);
            case SEMAINE -> ref = ref.plusWeeks(n);
            case JOUR -> { ref = ref.plusDays(n); selected = ref; }
        }
        refresh();
    }

    /** Bouton "Aujourd'hui" : revient à la date du jour. */
    @FXML private void aujourdhui() { ref = LocalDate.now(); selected = ref; refresh(); }

    /** Champ "Aller à une date" (touche Entrée) : saute directement à la date tapée (jj/mm/aaaa). */
    @FXML
    private void aller() {
        try {
            LocalDate d = LocalDate.parse(tfAller.getText().trim(), FR);
            ref = d; selected = d;
            tfAller.getStyleClass().remove("error-field");
            tfAller.clear();
            refresh();
        } catch (Exception e) {
            // date mal écrite → on met le champ en rouge (classe CSS "error-field")
            if (!tfAller.getStyleClass().contains("error-field")) tfAller.getStyleClass().add("error-field");
        }
    }

    @FXML private void nouveau()      { MainController.get().showForm(null, selected); }   // nouveau RDV, date du jour sélectionné pré-remplie

    // =====================================================================
    //                              RENDU
    // =====================================================================

    /** Redessine tout : la vue centrale (selon le mode) + le panneau de droite. */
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

    /** Charge depuis la base les RDV entre 2 dates et les range dans "data", groupés par jour. */
    private void load(LocalDate from, LocalDate to) {
        data = new HashMap<>();
        for (RendezVous r : RendezVousDAO.findBetween(from, to))
            // computeIfAbsent : si le jour n'a pas encore de liste, on en crée une, puis on ajoute le RDV
            data.computeIfAbsent(r.getDate(), k -> new ArrayList<>()).add(r);
    }

    // ----------------------------- MODE MOIS -----------------------------

    /** Premier jour à afficher dans la grille : le lundi de la semaine qui contient le 1er du mois. */
    private LocalDate monthStart(YearMonth ym) {
        LocalDate f = ym.atDay(1);
        // si le mois commence un dimanche (jour non affiché), on démarre le lundi suivant
        return f.getDayOfWeek() == DayOfWeek.SUNDAY ? f.plusDays(1)
                : f.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    /** Dessine la grille du mois : 6 colonnes (Lun→Sam) et 4 à 6 lignes (une par semaine). */
    private void drawMonth() {
        YearMonth ym = YearMonth.from(ref);
        LocalDate start = monthStart(ym);
        // nombre de semaines (lignes) à afficher, 6 au maximum
        int rows = 0;
        while (rows < 6 && !start.plusWeeks(rows).isAfter(ym.atEndOfMonth())) rows++;
        load(start, start.plusWeeks(rows).minusDays(1));   // une seule requête SQL pour tout le mois

        // GridPane = grille (colonnes × lignes)
        GridPane g = new GridPane();
        g.setHgap(8); g.setVgap(8);
        g.setPadding(new Insets(0, 4, 4, 0));
        // ligne 0 : les en-têtes de colonnes (Lun, Mar, ...) ; chaque colonne prend 1/6 de la largeur
        for (int c = 0; c < 6; c++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 6);
            cc.setHgrow(Priority.ALWAYS);
            g.getColumnConstraints().add(cc);
            Label h = new Label(JOURS[c]);
            h.getStyleClass().add("col-head");
            g.add(h, c, 0);
        }
        // lignes suivantes : une case par jour. Jour de la case = début + (7 jours × r semaines) + c jours (le dimanche n'est pas affiché)
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < 6; c++)
                g.add(monthCell(start.plusDays(7L * r + c), ym), c, r + 1);

        vue.setContent(g);   // on met la grille dans la zone centrale
        lblPeriode.setText(cap(ym.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.FRENCH))));   // ex : "Décembre 2026"
    }

    /** Dessine UNE case de la grille du mois : le numéro du jour + les premiers RDV. */
    private Node monthCell(LocalDate d, YearMonth ym) {
        VBox cell = new VBox(4);
        cell.getStyleClass().add("day-cell");
        cell.setMinHeight(96);
        cell.setPadding(new Insets(8));
        if (d.equals(selected)) cell.getStyleClass().add("day-selected");   // contour spécial pour le jour sélectionné

        // numéro du jour ; cercle coloré pour aujourd'hui ; gris clair si le jour appartient à un autre mois
        Label num = new Label(String.valueOf(d.getDayOfMonth()));
        num.getStyleClass().add("day-num");
        if (d.equals(LocalDate.now())) num.getStyleClass().add("today-circle");
        if (!YearMonth.from(d).equals(ym)) num.getStyleClass().add("other-month");
        cell.getChildren().add(num);

        // on affiche 3 RDV maximum, puis "+N de plus" (pour que la case ne devienne pas énorme)
        List<RendezVous> list = data.getOrDefault(d, List.of());
        int max = 3;
        for (int i = 0; i < Math.min(max, list.size()); i++) cell.getChildren().add(chip(list.get(i)));
        if (list.size() > max) {
            Label more = new Label("+" + (list.size() - max) + " de plus");
            more.getStyleClass().add("row-sub");
            cell.getChildren().add(more);
        }
        // clic sur la case = sélectionner ce jour (le panneau de droite se met à jour)
        cell.setOnMouseClicked(e -> { selected = d; refresh(); });
        return cell;
    }

    /** Une "chip" = petite étiquette colorée selon le statut, ex : "09:00 Sara E." */
    private Label chip(RendezVous r) {
        Label l = new Label(r.shortLabel());
        l.getStyleClass().addAll("chip", r.getStatut().css());   // "chip" = forme ; r.getStatut().css() = couleur
        l.setMaxWidth(Double.MAX_VALUE);
        l.setTextOverrun(OverrunStyle.ELLIPSIS);                 // texte trop long → "..."
        return l;
    }

    // ---------------------------- MODE SEMAINE ----------------------------

    /** Dessine la semaine : 6 colonnes (Lun→Sam), chacune avec la liste des RDV du jour. */
    private void drawWeek() {
        LocalDate start = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));   // lundi de la semaine
        load(start, start.plusDays(5));                                                   // lundi → samedi

        HBox box = new HBox(10);
        box.setPadding(new Insets(0, 4, 4, 0));
        for (int i = 0; i < 6; i++) {
            LocalDate d = start.plusDays(i);
            VBox col = new VBox(6);
            col.getStyleClass().add("day-cell");
            col.setPadding(new Insets(10));
            col.setMinHeight(380);
            col.setPrefWidth(1);                   // largeur de départ minuscule + hgrow ALWAYS = toutes les colonnes ont la même largeur
            col.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(col, Priority.ALWAYS);
            if (d.equals(selected)) col.getStyleClass().add("day-selected");

            // en-tête de colonne : "Lun 14" (mis en évidence si c'est aujourd'hui)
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
        // titre de la période : "14 – 19 décembre 2026"
        LocalDate end = start.plusDays(5);
        lblPeriode.setText(start.getDayOfMonth() + " – " + end.getDayOfMonth() + " "
                + end.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)));
    }

    // ------------------------------ MODE JOUR ------------------------------

    /** Dessine la liste des RDV d'un seul jour (le jour "ref"). */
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

    // ------------------------- PANNEAU DE DROITE -------------------------

    /** Panneau de droite : titre du jour sélectionné + la liste de ses rendez-vous. */
    private void drawSide() {
        List<RendezVous> list = RendezVousDAO.findBetween(selected, selected);   // from = to = un seul jour
        lblJourTitre.setText(longDate(selected));
        lblJourCount.setText(list.isEmpty() ? "Aucun rendez-vous"
                : list.size() + (list.size() > 1 ? " rendez-vous" : " rendez-vous"));
        listeJour.getChildren().clear();   // on vide l'ancienne liste avant de la remplir
        for (RendezVous r : list) listeJour.getChildren().add(row(r));
    }

    /** Une ligne de RDV : [heure] [nom du patient] ........ [badge statut]. Clic = ouvrir le formulaire. */
    private Node row(RendezVous r) {
        Label time = new Label(r.getHeure().toString());
        time.getStyleClass().add("row-time");
        Label name = new Label(r.getPatient().getNomComplet());
        name.getStyleClass().add("row-name");
        Region sp = new Region();                       // espace extensible : pousse le badge à droite
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label medecin = new Label(r.nomMedecin());
        medecin.getStyleClass().add("row-sub");
        HBox row = new HBox(12, time, new VBox(2, name, medecin), sp, Ui.badge(r.getStatut()));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("appt-row");
        row.setOnMouseClicked(e -> MainController.get().showForm(r, null));   // ouvre ce RDV en modification
        return row;
    }

    // =====================================================================
    //                            UTILITAIRES
    // =====================================================================

    /** Date en toutes lettres : "Lundi 14 décembre". */
    private String longDate(LocalDate d) {
        return JOURS_LONG[d.getDayOfWeek().getValue() - 1] + " " + d.getDayOfMonth() + " "
                + d.format(DateTimeFormatter.ofPattern("MMMM", Locale.FRENCH));
    }

    /** Met la 1re lettre en majuscule ("décembre 2026" → "Décembre 2026"). */
    private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}

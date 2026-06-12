package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.shared.TimeFormatter;
import com.musicmanager.view.observers.PlaybackObserver;
import com.musicmanager.view.util.HoverEffect;
import com.musicmanager.view.util.TagButtonStyler;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.DefaultStringConverter;
import javafx.util.converter.IntegerStringConverter;
import javafx.scene.layout.HBox;

/**
 * Controller JavaFX per la visualizzazione tabellare del catalogo delle tracce.
 *
 * <p>
 * Implementa il pattern <b>Passive View</b>: questa classe non mantiene
 * alcuno stato interno relativo ai dati di dominio, non contiene logica di
 * business e non ha alcun riferimento diretto al Model. L'unica
 * responsabilità è la renderizzazione dei dati ricevuti tramite il metodo
 * {@link #displayTracks(List)} e notifiche dall'observer pattern.
 * </p>
 *
 * @version 2.0.0 (JavaFX)
 * @since Sprint 1 — US-02
 */
public class TrackCatalogViewController implements CatalogObserver, PlaybackObserver {

    private static final Logger logger = LoggerFactory.getLogger(TrackCatalogViewController.class);

    @FXML
    private TableView<Track> trackTable;

    @FXML
    private TableColumn<Track, String> titleColumn;

    @FXML
    private TableColumn<Track, String> artistColumn;

    @FXML
    private TableColumn<Track, String> durationColumn;

    @FXML
    private TableColumn<Track, String> genreColumn;

    @FXML
    private TableColumn<Track, Integer> yearColumn;

    @FXML
    private Button btnRemove;

    private final ObservableList<Track> tracks = FXCollections.observableArrayList();
    private RemoveTrackListener removeTrackListener;
    private PlayTrackListener playTrackListener;
    private LoopTrackListener loopTrackListener;
    private EditTrackListener editTrackListener;
    private TagToggleListener tagToggleListener;
    private GenerateFromTagListener generateFromTagListener;
    private com.musicmanager.model.playback.state.PlaybackContext playbackContext;
    private boolean isPlaybackSource = false;

    @FXML
    public void initialize() {
        // Configura le colonne
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleColumn.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        titleColumn.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, event.getNewValue(), track.getAuthor(), track.getDuration(),
                        track.getGenre(), track.getYear());
            }
        });

        artistColumn.setCellValueFactory(new PropertyValueFactory<>("author"));
        artistColumn.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        artistColumn.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), event.getNewValue(), track.getDuration(),
                        track.getGenre(), track.getYear());
            }
        });

        durationColumn.setCellValueFactory(cellData -> javafx.beans.binding.Bindings.createStringBinding(
                () -> TimeFormatter.formatMinutesSeconds(cellData.getValue().getDuration())));
        durationColumn.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        durationColumn.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            int newDuration = track.getDuration();
            try {
                String newVal = event.getNewValue();
                if (newVal.contains(":")) {
                    String[] parts = newVal.split(":");
                    newDuration = Integer.parseInt(parts[0]) * 60 + Integer.parseInt(parts[1]);
                } else {
                    newDuration = Integer.parseInt(newVal);
                }
            } catch (Exception e) {
                logger.warn("Durata non valida: {}", event.getNewValue());
                trackTable.refresh();
                return;
            }
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), newDuration, track.getGenre(),
                        track.getYear());
            }
        });

        genreColumn.setCellValueFactory(new PropertyValueFactory<>("genre"));
        genreColumn.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        genreColumn.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), track.getDuration(),
                        event.getNewValue(), track.getYear());
            }
        });

        yearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));
        yearColumn.setCellFactory(createEditableCellFactory(new IntegerStringConverter()));
        yearColumn.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), track.getDuration(),
                        track.getGenre(), event.getNewValue());
            }
        });

        // Configura adattamento automatico della tabella allo schermo
        trackTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Configura colonna play
        configurePlayColumn();

        // Configura colonna tag (badge + menu contestuale di gestione)
        configureTagColumn();

        // Configura colonna delete
        configureDeleteColumn();

        trackTable.setItems(tracks);
        trackTable.setEditable(true);

        // Aggiungi RowFactory per evidenziare la traccia in riproduzione in modo
        // persistente
        trackTable.setRowFactory(tv -> new javafx.scene.control.TableRow<Track>() {
            @Override
            protected void updateItem(Track track, boolean empty) {
                super.updateItem(track, empty);
                if (track == null || empty) {
                    setStyle("");
                } else {
                    boolean isPlayingHere = isPlaybackSource && playbackContext != null
                            && playbackContext.getCurrentTrack() != null
                            && playbackContext.getCurrentTrack().getTitle().equals(track.getTitle())
                            && playbackContext.getCurrentTrack().getAuthor().equals(track.getAuthor());
                    if (isPlayingHere) {
                        setStyle("-fx-control-inner-background: #d6eaf8; -fx-background-color: #d6eaf8;");
                    } else {
                        setStyle("");
                    }
                }
            }
        });

        logger.debug("TrackCatalogViewController inizializzato");
    }

    /**
     * Imposta il contesto di riproduzione per permettere alla tabella di
     * conoscere la traccia attualmente in esecuzione (per evidenziarla).
     *
     * @param context il contesto di riproduzione
     */
    public void setPlaybackContext(com.musicmanager.model.playback.state.PlaybackContext context) {
        this.playbackContext = context;
    }

    /**
     * Indica se la tabella corrente è la sorgente della traccia in esecuzione.
     * Serve a mostrare l'evidenziazione e il pulsante di pausa unicamente
     * sulla sorgente attiva (Catalogo o Playlist).
     *
     * @param value true se è la sorgente attiva, false altrimenti
     */
    public void setIsPlaybackSource(boolean value) {
        this.isPlaybackSource = value;
        Platform.runLater(() -> trackTable.refresh());
    }

    /**
     * Aggiorna la vista reagendo ai cambiamenti di stato della riproduzione.
     *
     * @param track la traccia corrente
     * @param time  il tempo di riproduzione corrente
     */
    @Override
    public void update(Track track, int time) {
        Platform.runLater(() -> {
            if (trackTable.getEditingCell() == null) {
                trackTable.refresh();
            }
        });
    }

    /**
     * Registra il listener per l'azione di riproduzione della traccia.
     *
     * @param listener il listener del controller
     */
    public void addPlayTrackListener(PlayTrackListener listener) {
        this.playTrackListener = listener;
    }

    /**
     * Configura la colonna di riproduzione con pulsanti nelle righe.
     */
    private void configurePlayColumn() {
        TableColumn<Track, Void> playColumn = new TableColumn<>("Play");
        playColumn.setPrefWidth(60);
        playColumn.setResizable(false);
        playColumn.setSortable(false);

        playColumn.setCellFactory(col -> new TableCell<Track, Void>() {
            private final Button playBtn = new Button("▶");

            {
                playBtn.setStyle(
                        "-fx-font-size: 11; " +
                                "-fx-font-weight: bold; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-color: #3d5a99; " + // Blue
                                "-fx-cursor: hand; " +
                                "-fx-alignment: center; " +
                                "-fx-min-width: 26; " +
                                "-fx-max-width: 26; " +
                                "-fx-min-height: 26; " +
                                "-fx-max-height: 26; " +
                                "-fx-padding: 0; " +
                                "-fx-background-radius: 999;");

                playBtn.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size() && playTrackListener != null) {
                        Track track = getTableView().getItems().get(idx);
                        if (track != null) {
                            playTrackListener.onPlayTrack(track);
                        }
                    }
                });
            }

            @Override
            public void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    int idx = getIndex();
                    if (idx < 0 || idx >= getTableView().getItems().size()) {
                        setGraphic(null);
                        return;
                    }
                    Track current = getTableView().getItems().get(idx);
                    boolean isCurrentAndPlaying = false;
                    if (playbackContext != null && current != null) {
                        Track playingTrack = playbackContext.getCurrentTrack();
                        boolean isPlayingState = playbackContext
                                .getState() instanceof com.musicmanager.model.playback.state.PlayingState;
                        if (isPlaybackSource && playingTrack != null
                                && playingTrack.getTitle().equals(current.getTitle())
                                && playingTrack.getAuthor().equals(current.getAuthor()) && isPlayingState) {
                            isCurrentAndPlaying = true;
                        }
                    }

                    if (isCurrentAndPlaying) {
                        playBtn.setText("⏸");
                        playBtn.setStyle(
                                "-fx-font-size: 11; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-text-fill: white; " +
                                        "-fx-background-color: #e67e22; " + // Orange
                                        "-fx-cursor: hand; " +
                                        "-fx-alignment: center; " +
                                        "-fx-min-width: 26; " +
                                        "-fx-max-width: 26; " +
                                        "-fx-min-height: 26; " +
                                        "-fx-max-height: 26; " +
                                        "-fx-padding: 0; " +
                                        "-fx-background-radius: 999;");
                        HoverEffect.apply(playBtn, "#e67e22", "#d35400");
                    } else {
                        playBtn.setText("▶");
                        playBtn.setStyle(
                                "-fx-font-size: 11; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-text-fill: white; " +
                                        "-fx-background-color: #3d5a99; " + // Blue
                                        "-fx-cursor: hand; " +
                                        "-fx-alignment: center; " +
                                        "-fx-min-width: 26; " +
                                        "-fx-max-width: 26; " +
                                        "-fx-min-height: 26; " +
                                        "-fx-max-height: 26; " +
                                        "-fx-padding: 0; " +
                                        "-fx-background-radius: 999;");
                        HoverEffect.apply(playBtn, "#3d5a99", "#2c447a");
                    }
                    setGraphic(playBtn);
                }
            }
        });

        trackTable.getColumns().add(0, playColumn);
        logger.debug("Colonna play configurata");
    }

    /**
     * Aggiorna la tabella con la lista di tracce fornita.
     *
     * @param trackList la lista di tracce da visualizzare
     */
    public void displayTracks(List<Track> trackList) {
        if (trackList == null) {
            tracks.clear();
        } else {
            tracks.setAll(trackList);
        }
        logger.debug("Tabella aggiornata con {} tracce", tracks.size());
    }

    /**
     * Restituisce la traccia attualmente selezionata nella tabella.
     *
     * @return la traccia selezionata, o null se nessuna riga è selezionata
     */
    public Track getSelectedTrack() {
        return trackTable.getSelectionModel().getSelectedItem();
    }

    /**
     * Registra il listener per il pulsante di rimozione.
     *
     * @param listener il listener del controller
     */
    public void addRemoveTrackListener(RemoveTrackListener listener) {
        this.removeTrackListener = listener;
        btnRemove.setOnAction(event -> listener.onRemoveTrack(getSelectedTrack()));
    }

    /**
     * Configura la colonna Azioni con due pulsanti per ogni riga:
     * un pulsante "🔂" per il loop della singola traccia e un pulsante "×" per
     * la rimozione. Entrambi sono contenuti in un HBox.
     */
    private void configureDeleteColumn() {
        TableColumn<Track, Void> actionsColumn = new TableColumn<>("Azioni");
        actionsColumn.setPrefWidth(100);
        actionsColumn.setResizable(false);
        actionsColumn.setSortable(false);

        actionsColumn.setCellFactory(col -> new TableCell<Track, Void>() {
            private final Button loopBtn = new Button("\uD83D\uDD02");
            private final Button deleteBtn = new Button("×");
            private final HBox box = new HBox(6, loopBtn, deleteBtn);

            {
                box.setAlignment(javafx.geometry.Pos.CENTER);

                // Stile bottone Loop traccia
                loopBtn.setStyle(
                        "-fx-font-size: 11; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-color: #2980b9; " +
                                "-fx-cursor: hand; " +
                                "-fx-alignment: center; " +
                                "-fx-min-width: 26; -fx-max-width: 26; " +
                                "-fx-min-height: 26; -fx-max-height: 26; " +
                                "-fx-padding: 0; " +
                                "-fx-background-radius: 999;");
                HoverEffect.apply(loopBtn, "#2980b9", "#1f6da3");
                loopBtn.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size() && loopTrackListener != null) {
                        Track track = getTableView().getItems().get(idx);
                        if (track != null) {
                            loopTrackListener.onLoopTrack(track);
                        }
                    }
                });

                // Stile bottone Delete (invariato)
                deleteBtn.setStyle(
                        "-fx-font-size: 13; " +
                                "-fx-font-weight: bold; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-color: #e74c3c; " +
                                "-fx-cursor: hand; " +
                                "-fx-alignment: center; " +
                                "-fx-min-width: 26; -fx-max-width: 26; " +
                                "-fx-min-height: 26; -fx-max-height: 26; " +
                                "-fx-padding: 0; " +
                                "-fx-background-radius: 999;");
                HoverEffect.apply(deleteBtn, "#e74c3c", "#c0392b");
                deleteBtn.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size() && removeTrackListener != null) {
                        Track track = getTableView().getItems().get(idx);
                        if (track != null) {
                            removeTrackListener.onRemoveTrack(track);
                        }
                    }
                });
            }

            @Override
            public void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(box);
                }
            }
        });

        trackTable.getColumns().add(actionsColumn);
        logger.debug("Colonna azioni configurata (loop traccia + delete)");
    }

    /**
     * Configura la colonna "Tag": ogni cella mostra <b>tre pulsanti</b> (uno per
     * {@link VisualTag}) che funzionano da toggle. Un pulsante appare acceso e
     * colorato col colore caratteristico del tag quando la traccia lo possiede
     * (rosa pesca = FAVORITE, nero = EXPLICIT, arancione = NEW_RELEASE),
     * altrimenti resta in uno stato neutro grigio.
     *
     * <p><b>Passive View:</b> la cella non scrive mai sul Model. Cliccando un
     * pulsante si notifica soltanto il {@link TagToggleListener} con il nuovo
     * stato desiderato; sarà il Controller a invocare il Model. Lo stato acceso/
     * spento è ricalcolato in {@link TableCell#updateItem} leggendo
     * {@link Track#getTags()}: poiché la tabella viene ripopolata da
     * {@link #onCatalogUpdated(List)} dopo la notifica del Model, i colori si
     * aggiornano da soli senza refresh manuale.</p>
     *
     * <p>Il click <b>destro</b> sulla cella apre il menu "Genera playlist dal
     * tag" (US-21), che notifica il {@link GenerateFromTagListener}.</p>
     */
    private void configureTagColumn() {
        TableColumn<Track, Void> tagColumn = new TableColumn<>("Tag");
        tagColumn.setPrefWidth(150);
        tagColumn.setResizable(false);
        tagColumn.setSortable(false);

        tagColumn.setCellFactory(col -> new TableCell<Track, Void>() {
            private final Button favoriteBtn = new Button(TagButtonStyler.glyph(VisualTag.FAVORITE));
            private final Button explicitBtn = new Button(TagButtonStyler.glyph(VisualTag.EXPLICIT));
            private final Button newReleaseBtn = new Button(TagButtonStyler.glyph(VisualTag.NEW_RELEASE));
            private final HBox box = new HBox(6, favoriteBtn, explicitBtn, newReleaseBtn);

            {
                box.setAlignment(javafx.geometry.Pos.CENTER);
                wireTagButton(favoriteBtn, VisualTag.FAVORITE);
                wireTagButton(explicitBtn, VisualTag.EXPLICIT);
                wireTagButton(newReleaseBtn, VisualTag.NEW_RELEASE);

                // Click destro sulla cella → menu "Genera playlist dal tag" (US-21).
                box.setOnContextMenuRequested(event -> {
                    showGenerateFromTagMenu(box, event.getScreenX(), event.getScreenY());
                    event.consume();
                });
            }

            /**
             * Collega un pulsante-tag: al click notifica il toggle con lo stato
             * opposto a quello corrente della traccia (Passive View).
             */
            private void wireTagButton(Button button, VisualTag tag) {
                button.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx < 0 || idx >= getTableView().getItems().size()) {
                        return;
                    }
                    Track track = getTableView().getItems().get(idx);
                    if (track != null && tagToggleListener != null) {
                        boolean willBeSelected = !track.getTags().contains(tag);
                        tagToggleListener.onTagToggle(track, tag, willBeSelected);
                    }
                });
            }

            @Override
            public void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                    return;
                }
                int idx = getIndex();
                if (idx < 0 || idx >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                java.util.Set<VisualTag> tags = getTableView().getItems().get(idx).getTags();
                TagButtonStyler.apply(favoriteBtn, VisualTag.FAVORITE, tags.contains(VisualTag.FAVORITE));
                TagButtonStyler.apply(explicitBtn, VisualTag.EXPLICIT, tags.contains(VisualTag.EXPLICIT));
                TagButtonStyler.apply(newReleaseBtn, VisualTag.NEW_RELEASE, tags.contains(VisualTag.NEW_RELEASE));
                setGraphic(box);
            }
        });

        trackTable.getColumns().add(tagColumn);
        logger.debug("Colonna tag configurata (3 pulsanti toggle)");
    }

    /**
     * Mostra il menu contestuale "Genera playlist dal tag" (US-21 T21.2): una
     * voce per ogni {@link VisualTag} che, se scelta, notifica il
     * {@link GenerateFromTagListener}. La View non istanzia strategie né accede
     * al Model (Passive View).
     *
     * @param anchor  il nodo a cui ancorare il menu
     * @param screenX coordinata X (schermo) del punto di apertura
     * @param screenY coordinata Y (schermo) del punto di apertura
     */
    private void showGenerateFromTagMenu(Node anchor, double screenX, double screenY) {
        ContextMenu menu = new ContextMenu();
        for (VisualTag tag : VisualTag.values()) {
            MenuItem item = new MenuItem("🎵  Genera playlist: " + TagButtonStyler.label(tag));
            item.setOnAction(event -> {
                if (generateFromTagListener != null) {
                    generateFromTagListener.onGenerateFromTag(tag);
                }
            });
            menu.getItems().add(item);
        }
        menu.show(anchor, screenX, screenY);
    }

    /**
     * Registra il listener invocato quando l'utente seleziona/deseleziona un
     * tag dal pannello contestuale. Punto d'aggancio per il Controller
     * (pattern Passive View).
     *
     * @param listener il listener del controller
     */
    public void addTagToggleListener(TagToggleListener listener) {
        this.tagToggleListener = listener;
    }

    /**
     * Registra il listener invocato quando l'utente richiede la generazione di
     * una playlist a partire da un {@link VisualTag} (voce "Genera playlist dal
     * tag" del menu contestuale). Punto d'aggancio per il Controller
     * (pattern Passive View): la View non istanzia strategie né accede al Model.
     *
     * @param listener il listener del controller
     */
    public void addGenerateFromTagListener(GenerateFromTagListener listener) {
        this.generateFromTagListener = listener;
    }

    /**
     * Restituisce il TableView per l'integrazione con il layout.
     *
     * @return il TableView
     */
    public TableView<Track> getTrackTable() {
        return trackTable;
    }

    /**
     * Abilita la selezione multipla nel TableView (per il workflow di aggiunta a
     * playlist).
     */
    public void enableMultiSelectMode() {
        trackTable.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.MULTIPLE);
        logger.debug("Modalità selezione multipla abilitata");
    }

    /**
     * Disabilita la selezione multipla e torna alla selezione singola.
     */
    public void disableMultiSelectMode() {
        trackTable.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.SINGLE);
        logger.debug("Modalità selezione singola abilitata");
    }

    /**
     * Restituisce la lista di tracce attualmente selezionate nella tabella.
     *
     * @return lista di tracce selezionate (vuota se nessuna selezione)
     */
    public java.util.List<Track> getSelectedTracks() {
        return new java.util.ArrayList<>(trackTable.getSelectionModel().getSelectedItems());
    }

    @Override
    public void onCatalogUpdated(List<Track> trackList) {
        Platform.runLater(() -> displayTracks(trackList));
    }

    /**
     * Interfaccia per il listener di rimozione di una traccia.
     */
    public interface RemoveTrackListener {
        void onRemoveTrack(Track track);
    }

    /**
     * Interfaccia per il listener di riproduzione di una traccia.
     */
    public interface PlayTrackListener {
        void onPlayTrack(Track track);
    }

    /**
     * Listener per l'azione "Loop singola traccia" dalla colonna Azioni.
     */
    public interface LoopTrackListener {
        void onLoopTrack(Track track);
    }

    /**
     * Interfaccia per il listener di modifica traccia.
     */
    public interface EditTrackListener {
        void onEditTrack(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre,
                int newYear);
    }

    /**
     * Listener per l'aggiunta/rimozione di un {@link VisualTag} dal pannello
     * contestuale dei tag.
     *
     * <p>Canale di comunicazione View → Controller: la View emette l'evento, il
     * Controller lo valida e aggiorna il Model. La View non conosce il Model.</p>
     */
    public interface TagToggleListener {
        /**
         * Notifica il toggle di un tag su una traccia.
         *
         * @param track    la traccia interessata
         * @param tag      il tag selezionato/deselezionato
         * @param selected {@code true} se il tag va aggiunto (check attivo),
         *                 {@code false} se va rimosso (check disattivato)
         */
        void onTagToggle(Track track, VisualTag tag, boolean selected);
    }

    /**
     * Listener per l'azione "Crea da Tag": richiesta di generare una nuova
     * playlist contenente tutti i brani marcati con un determinato
     * {@link VisualTag}.
     *
     * <p>Canale View → Controller: la View notifica solo il tag scelto; sarà il
     * Controller a chiedere il nome, istanziare la strategia di filtraggio e
     * invocare il Model.</p>
     */
    public interface GenerateFromTagListener {
        /**
         * Notifica la richiesta di generare una playlist dal tag indicato.
         *
         * @param tag il tag visivo da usare come criterio di generazione
         */
        void onGenerateFromTag(VisualTag tag);
    }

    /**
     * Crea un cell factory per l'editing che impedisce la modifica se la traccia è in riproduzione.
     *
     * @param converter il convertitore da Stringa a Tipo
     * @return il cell factory
     */
    private <T> javafx.util.Callback<TableColumn<Track, T>, TableCell<Track, T>> createEditableCellFactory(javafx.util.StringConverter<T> converter) {
        return col -> new TextFieldTableCell<>(converter) {
            @Override
            public void startEdit() {
                Track track = getTableRow().getItem();
                if (track != null && playbackContext != null) {
                    Track playing = playbackContext.getCurrentTrack();
                    boolean isPlaying = playbackContext.getState() instanceof com.musicmanager.model.playback.state.PlayingState;
                    if (playing != null && playing.getTitle().equals(track.getTitle()) && playing.getAuthor().equals(track.getAuthor()) && isPlaying) {
                        logger.debug("Modifica bloccata: la traccia {} è in riproduzione", track.getTitle());
                        return; // Non avviare la modifica
                    }
                }
                super.startEdit();
            }
        };
    }

    /**
     * Registra il listener per il bottone "Loop traccia" nella colonna Azioni.
     *
     * @param listener il listener del controller
     */
    public void addLoopTrackListener(LoopTrackListener listener) {
        this.loopTrackListener = listener;
    }

    /**
     * Registra il listener per la modifica della traccia nella tabella.
     *
     * @param listener il listener del controller
     */
    public void setEditTrackListener(EditTrackListener listener) {
        this.editTrackListener = listener;
    }
}

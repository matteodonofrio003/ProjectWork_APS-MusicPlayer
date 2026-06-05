package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;
import javafx.scene.layout.HBox;

/**
 * Controller JavaFX per la visualizzazione tabellare del catalogo delle tracce.
 *
 * <p>Implementa il pattern <b>Passive View</b>: questa classe non mantiene
 * alcuno stato interno relativo ai dati di dominio, non contiene logica di
 * business e non ha alcun riferimento diretto al Model. L'unica
 * responsabilità è la renderizzazione dei dati ricevuti tramite il metodo
 * {@link #displayTracks(List)} e notifiche dall'observer pattern.</p>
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
    private com.musicmanager.model.playback.state.PlaybackContext playbackContext;
    private boolean isPlaybackSource = false;

    @FXML
    public void initialize() {
        // Configura le colonne
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        titleColumn.setOnEditCommit(event -> logger.debug("Modifica titolo: {}", event.getNewValue()));

        artistColumn.setCellValueFactory(new PropertyValueFactory<>("author"));
        artistColumn.setCellFactory(TextFieldTableCell.forTableColumn());
        artistColumn.setOnEditCommit(event -> logger.debug("Modifica autore: {}", event.getNewValue()));

        durationColumn.setCellValueFactory(cellData -> 
            javafx.beans.binding.Bindings.createStringBinding(
                () -> formatDuration(cellData.getValue().getDuration())
            )
        );
        durationColumn.setCellFactory(TextFieldTableCell.forTableColumn());

        genreColumn.setCellValueFactory(new PropertyValueFactory<>("genre"));
        genreColumn.setCellFactory(TextFieldTableCell.forTableColumn());

        yearColumn.setCellValueFactory(new PropertyValueFactory<>("year"));
        yearColumn.setCellFactory(TextFieldTableCell.forTableColumn(new IntegerStringConverter()));

        // Configura adattamento automatico della tabella allo schermo
        trackTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Configura colonna play
        configurePlayColumn();

        // Configura colonna delete
        configureDeleteColumn();

        trackTable.setItems(tracks);
        trackTable.setEditable(true);

        // Aggiungi RowFactory per evidenziare la traccia in riproduzione in modo persistente
        trackTable.setRowFactory(tv -> new javafx.scene.control.TableRow<Track>() {
            @Override
            protected void updateItem(Track track, boolean empty) {
                super.updateItem(track, empty);
                if (track == null || empty) {
                    setStyle("");
                } else {
                    boolean isPlayingHere = isPlaybackSource && playbackContext != null && playbackContext.getCurrentTrack() != null 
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
        Platform.runLater(() -> trackTable.refresh());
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
                    "-fx-background-radius: 999;" 
                );

                playBtn.setOnAction(event -> {
                    Track track = getTableView().getItems().get(getIndex());
                    if (playTrackListener != null && track != null) {
                        playTrackListener.onPlayTrack(track);
                    }
                });
            }

            @Override
            public void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Track current = getTableView().getItems().get(getIndex());
                    boolean isCurrentAndPlaying = false;
                    if (playbackContext != null && current != null) {
                        Track playingTrack = playbackContext.getCurrentTrack();
                        boolean isPlayingState = playbackContext.getState() instanceof com.musicmanager.model.playback.state.PlayingState;
                        if (isPlaybackSource && playingTrack != null && playingTrack.getTitle().equals(current.getTitle()) && playingTrack.getAuthor().equals(current.getAuthor()) && isPlayingState) {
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
                            "-fx-background-radius: 999;"
                        );
                        playBtn.setOnMouseEntered(e -> playBtn.setStyle(playBtn.getStyle() + "-fx-background-color: #d35400;"));
                        playBtn.setOnMouseExited(e -> playBtn.setStyle(playBtn.getStyle() + "-fx-background-color: #e67e22;"));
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
                            "-fx-background-radius: 999;"
                        );
                        playBtn.setOnMouseEntered(e -> playBtn.setStyle(playBtn.getStyle() + "-fx-background-color: #2c447a;"));
                        playBtn.setOnMouseExited(e -> playBtn.setStyle(playBtn.getStyle() + "-fx-background-color: #3d5a99;"));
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
                    "-fx-background-radius: 999;"
                );
                loopBtn.setOnMouseEntered(e -> loopBtn.setStyle(loopBtn.getStyle() + "-fx-background-color: #1f6da3;"));
                loopBtn.setOnMouseExited(e -> loopBtn.setStyle(loopBtn.getStyle() + "-fx-background-color: #2980b9;"));
                loopBtn.setOnAction(event -> {
                    Track track = getTableView().getItems().get(getIndex());
                    if (loopTrackListener != null && track != null) {
                        loopTrackListener.onLoopTrack(track);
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
                    "-fx-background-radius: 999;"
                );
                deleteBtn.setOnMouseEntered(e -> deleteBtn.setStyle(deleteBtn.getStyle() + "-fx-background-color: #c0392b;"));
                deleteBtn.setOnMouseExited(e -> deleteBtn.setStyle(deleteBtn.getStyle() + "-fx-background-color: #e74c3c;"));
                deleteBtn.setOnAction(event -> {
                    Track track = getTableView().getItems().get(getIndex());
                    if (removeTrackListener != null && track != null) {
                        removeTrackListener.onRemoveTrack(track);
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
     * Restituisce il TableView per l'integrazione con il layout.
     *
     * @return il TableView
     */
    public TableView<Track> getTrackTable() {
        return trackTable;
    }

    /**
     * Abilita la selezione multipla nel TableView (per il workflow di aggiunta a playlist).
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

    private String formatDuration(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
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
     * Registra il listener per il bottone "Loop traccia" nella colonna Azioni.
     *
     * @param listener il listener del controller
     */
    public void addLoopTrackListener(LoopTrackListener listener) {
        this.loopTrackListener = listener;
    }
}

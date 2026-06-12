package com.musicmanager.controller;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.shared.TimeFormatter;
import com.musicmanager.view.util.HoverEffect;
import com.musicmanager.view.util.TagButtonStyler;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import com.musicmanager.view.observers.PlaybackObserver;
import javafx.application.Platform;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.DefaultStringConverter;
import javafx.util.converter.IntegerStringConverter;

/**
 * Controller JavaFX per la visualizzazione di una singola Playlist.
 *
 * <p>
 * Gestisce la visualizzazione dinamica della playlist:
 * - Se vuota: mostra un grande pulsante "+ Aggiungi una traccia alla playlist"
 * - Se popolata: mostra una TableView (sola lettura) con pulsante in alto a
 * destra
 * </p>
 *
 * @version 1.0.0
 * @since Sprint 2 — Gestione Playlist
 */
public class PlaylistViewController implements PlaybackObserver, CatalogObserver {

    private static final Logger logger = LoggerFactory.getLogger(PlaylistViewController.class);

    @FXML
    private Label playlistNameLabel;

    @FXML
    private Button btnAddTracksToPlaylist;

    @FXML
    private Button btnPlayPlaylist;

    @FXML
    private Button btnDeletePlaylist;

    @FXML
    private VBox centerContainer;

    private AddTracksListener addTracksListener;
    private RemoveTrackListener removeTrackListener;
    private PlayTrackListener playTrackListener;
    private LoopTrackListener loopTrackListener;
    private EditTrackListener editTrackListener;
    private TagToggleListener tagToggleListener;
    private ReorderTrackListener reorderTrackListener;
    private Runnable playPlaylistListener;
    private Runnable deletePlaylistListener;
    private TableView<Track> playlistTable;
    private com.musicmanager.model.playback.state.PlaybackContext playbackContext;
    private boolean isPlaybackSource = false;

    @FXML
    public void initialize() {
        logger.debug("PlaylistViewController inizializzato");
        btnAddTracksToPlaylist.setOnAction(event -> {
            if (addTracksListener != null) {
                addTracksListener.onAddTracks();
            }
        });
        if (btnPlayPlaylist != null) {
            HoverEffect.apply(btnPlayPlaylist, "#3d5a99", "#2c447a");
            btnPlayPlaylist.setOnAction(event -> {
                if (playPlaylistListener != null) {
                    playPlaylistListener.run();
                }
            });
        }
        if (btnDeletePlaylist != null) {
            HoverEffect.apply(btnDeletePlaylist, "#e74c3c", "#c0392b");
            btnDeletePlaylist.setOnAction(event -> {
                if (deletePlaylistListener != null) {
                    deletePlaylistListener.run();
                }
            });
        }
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
     * Registra il listener per la riproduzione dell'intera playlist.
     *
     * @param listener il listener da eseguire al click del tasto Play Playlist
     */
    public void setPlayPlaylistListener(Runnable listener) {
        this.playPlaylistListener = listener;
    }

    /**
     * Registra il listener per l'eliminazione definitiva della playlist.
     * La View inoltra solo l'evento al Controller, che si occupa di mostrare
     * il dialogo di conferma ed eseguire il Command.
     *
     * @param listener il listener da eseguire al click del tasto Elimina Playlist
     */
    public void setDeletePlaylistListener(Runnable listener) {
        this.deletePlaylistListener = listener;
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
        Platform.runLater(() -> {
            if (playlistTable != null) {
                playlistTable.refresh();
            }
        });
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
            if (playlistTable != null && playlistTable.getEditingCell() == null) {
                playlistTable.refresh();
            }
        });
    }

    /**
     * Reagisce alle mutazioni del catalogo/Model (incluse aggiunte e rimozioni
     * di {@link VisualTag}) rinfrescando la tabella.
     *
     * <p>Poiché le tracce della playlist sono le <b>stesse istanze</b> presenti
     * nel catalogo, un tag modificato altrove (es. dalla vista catalogo) diventa
     * immediatamente visibile anche qui: basta ridisegnare le righe. Lo snapshot
     * ricevuto non viene usato perché la playlist mostra il proprio
     * sottoinsieme, non l'intero catalogo.</p>
     *
     * @param tracks lo snapshot aggiornato del catalogo (non utilizzato)
     */
    @Override
    public void onCatalogUpdated(List<Track> tracks) {
        Platform.runLater(() -> {
            if (playlistTable != null && playlistTable.getEditingCell() == null) {
                playlistTable.refresh();
            }
        });
    }

    /**
     * Registra il listener per la riproduzione di una traccia.
     *
     * @param listener il listener
     */
    public void setPlayTrackListener(PlayTrackListener listener) {
        this.playTrackListener = listener;
    }

    /**
     * Imposta il nome della playlist nel titolo.
     *
     * @param playlistName il nome della playlist
     */
    public void setPlaylistName(String playlistName) {
        playlistNameLabel.setText("🎵 " + playlistName);
        logger.debug("Nome playlist impostato: {}", playlistName);
    }

    /**
     * Visualizza le tracce della playlist.
     * Se la lista è vuota, mostra un pulsante grande di aggiunta.
     * Se la lista è popolata, mostra una TableView.
     *
     * @param tracks la lista di tracce della playlist
     */
    public void displayPlaylistTracks(List<Track> tracks) {
        centerContainer.getChildren().clear();

        if (tracks == null || tracks.isEmpty()) {
            // Playlist vuota: mostra pulsante grande
            displayEmptyPlaylistView();
        } else {
            // Playlist popolata: mostra tabella
            displayPlaylistTableView(tracks);
        }
        logger.debug("Playlist visualizzata con {} tracce", tracks != null ? tracks.size() : 0);
    }

    /**
     * Mostra il layout quando la playlist è vuota.
     */
    private void displayEmptyPlaylistView() {
        btnAddTracksToPlaylist.setVisible(false);

        VBox emptyBox = new VBox(20);
        emptyBox.setAlignment(Pos.CENTER);
        emptyBox.setStyle("-fx-alignment: center;");

        Label emptyLabel = new Label("La playlist è vuota");
        emptyLabel.setStyle("-fx-font-size: 18; -fx-text-fill: #666;");

        Button btnAddFirst = new Button("➕ Aggiungi una traccia alla playlist");
        btnAddFirst.setStyle("-fx-font-size: 14; -fx-padding: 15 30 15 30;");
        btnAddFirst.setOnAction(event -> {
            if (addTracksListener != null) {
                addTracksListener.onAddTracks();
            }
        });

        emptyBox.getChildren().addAll(emptyLabel, btnAddFirst);
        centerContainer.getChildren().add(emptyBox);
    }

    /**
     * Mostra il layout quando la playlist contiene tracce.
     */
    private void displayPlaylistTableView(List<Track> tracks) {
        // Crediamo una nuova TableView con le colonne
        playlistTable = createPlaylistTable();
        playlistTable.setItems(FXCollections.observableArrayList(tracks));

        // Aggiungiamo la tabella al container
        VBox.setVgrow(playlistTable, javafx.scene.layout.Priority.ALWAYS);
        centerContainer.getChildren().add(playlistTable);

        btnAddTracksToPlaylist.setVisible(true);
    }

    /**
     * Crea e configura una TableView per la visualizzazione delle tracce della
     * playlist.
     *
     * @return la TableView configurata (sola lettura)
     */
    @SuppressWarnings("unchecked")
    private TableView<Track> createPlaylistTable() {
        TableView<Track> table = new TableView<>();
        table.setStyle("-fx-font-size: 11;");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        table.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Track> row = new javafx.scene.control.TableRow<Track>() {
                @Override
                protected void updateItem(Track track, boolean empty) {
                    super.updateItem(track, empty);
                    applyDefaultStyle(this);
                }
            };

            row.setOnDragDetected(event -> {
                boolean isPaused = playbackContext == null || playbackContext.getState() instanceof com.musicmanager.model.playback.state.PausedState;
                if (!row.isEmpty() && isPaused) {
                    Integer index = row.getIndex();
                    javafx.scene.input.Dragboard db = row.startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
                    db.setDragView(row.snapshot(null, null));
                    javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
                    cc.putString(String.valueOf(index));
                    db.setContent(cc);
                    event.consume();
                }
            });

            row.setOnDragOver(event -> {
                javafx.scene.input.Dragboard db = event.getDragboard();
                if (db.hasString()) {
                    int sourceIndex = Integer.parseInt(db.getString());
                    if (row.getIndex() != sourceIndex) {
                        event.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
                        applyDefaultStyle(row);
                        if (!row.isEmpty()) {
                            double y = event.getY();
                            if (y < row.getHeight() / 2) {
                                row.setStyle(row.getStyle() + "; -fx-border-color: #e67e22; -fx-border-width: 2 0 0 0;");
                            } else {
                                row.setStyle(row.getStyle() + "; -fx-border-color: #e67e22; -fx-border-width: 0 0 2 0;");
                            }
                        }
                        event.consume();
                    }
                }
            });

            row.setOnDragExited(event -> {
                applyDefaultStyle(row);
                event.consume();
            });

            row.setOnDragDropped(event -> {
                javafx.scene.input.Dragboard db = event.getDragboard();
                if (db.hasString()) {
                    int draggedIndex = Integer.parseInt(db.getString());
                    int dropIndex;

                    if (row.isEmpty()) {
                        dropIndex = table.getItems().size();
                    } else {
                        double y = event.getY();
                        if (y < row.getHeight() / 2) {
                            dropIndex = row.getIndex();
                        } else {
                            dropIndex = row.getIndex() + 1;
                        }
                    }

                    if (draggedIndex < dropIndex) {
                        dropIndex--; 
                    }

                    if (draggedIndex != dropIndex) {
                        if (reorderTrackListener != null) {
                            reorderTrackListener.onReorderTrack(draggedIndex, dropIndex);
                        }
                    }

                    event.setDropCompleted(true);
                    table.getSelectionModel().select(dropIndex);
                    event.consume();
                }
            });

            return row;
        });

        // Colonna Play
        TableColumn<Track, Void> playCol = new TableColumn<>("Play");
        playCol.setPrefWidth(60);
        playCol.setResizable(false);
        playCol.setSortable(false);
        playCol.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("▶");
            {
                btn.setStyle(
                        "-fx-font-size: 11; " +
                                "-fx-font-weight: bold; " +
                                "-fx-text-fill: white; " +
                                "-fx-background-color: #3d5a99; " + // Blue
                                "-fx-cursor: hand; " +
                                "-fx-alignment: center; " +
                                "-fx-min-width: 24; " +
                                "-fx-max-width: 24; " +
                                "-fx-min-height: 24; " +
                                "-fx-max-height: 24; " +
                                "-fx-padding: 0; " +
                                "-fx-background-radius: 999;");

                btn.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size() && playTrackListener != null) {
                        playTrackListener.onPlayTrack(getTableView().getItems().get(idx));
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Track current = getTableView().getItems().get(getIndex());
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
                        btn.setText("⏸");
                        btn.setStyle(
                                "-fx-font-size: 11; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-text-fill: white; " +
                                        "-fx-background-color: #e67e22; " + // Orange
                                        "-fx-cursor: hand; " +
                                        "-fx-alignment: center; " +
                                        "-fx-min-width: 24; " +
                                        "-fx-max-width: 24; " +
                                        "-fx-min-height: 24; " +
                                        "-fx-max-height: 24; " +
                                        "-fx-padding: 0; " +
                                        "-fx-background-radius: 999;");
                        HoverEffect.apply(btn, "#e67e22", "#d35400");
                    } else {
                        btn.setText("▶");
                        btn.setStyle(
                                "-fx-font-size: 11; " +
                                        "-fx-font-weight: bold; " +
                                        "-fx-text-fill: white; " +
                                        "-fx-background-color: #3d5a99; " + // Blue
                                        "-fx-cursor: hand; " +
                                        "-fx-alignment: center; " +
                                        "-fx-min-width: 24; " +
                                        "-fx-max-width: 24; " +
                                        "-fx-min-height: 24; " +
                                        "-fx-max-height: 24; " +
                                        "-fx-padding: 0; " +
                                        "-fx-background-radius: 999;");
                        HoverEffect.apply(btn, "#3d5a99", "#2c447a");
                    }
                    setGraphic(btn);
                }
            }
        });

        // Colonna Titolo
        TableColumn<Track, String> titleCol = new TableColumn<>("Titolo");
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleCol.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        titleCol.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, event.getNewValue(), track.getAuthor(), track.getDuration(),
                        track.getGenre(), track.getYear());
            }
        });
        titleCol.setPrefWidth(250);

        // Colonna Autore
        TableColumn<Track, String> authorCol = new TableColumn<>("Autore");
        authorCol.setCellValueFactory(new PropertyValueFactory<>("author"));
        authorCol.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        authorCol.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), event.getNewValue(), track.getDuration(),
                        track.getGenre(), track.getYear());
            }
        });
        authorCol.setPrefWidth(200);

        // Colonna Durata
        TableColumn<Track, String> durationCol = new TableColumn<>("Durata");
        durationCol.setCellValueFactory(cellData -> javafx.beans.binding.Bindings.createStringBinding(
                () -> TimeFormatter.formatMinutesSeconds(cellData.getValue().getDuration())));
        durationCol.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        durationCol.setOnEditCommit(event -> {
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
                if (playlistTable != null)
                    playlistTable.refresh();
                return;
            }
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), newDuration, track.getGenre(),
                        track.getYear());
            }
        });
        durationCol.setPrefWidth(100);

        // Colonna Genere
        TableColumn<Track, String> genreCol = new TableColumn<>("Genere");
        genreCol.setCellValueFactory(new PropertyValueFactory<>("genre"));
        genreCol.setCellFactory(createEditableCellFactory(new DefaultStringConverter()));
        genreCol.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), track.getDuration(),
                        event.getNewValue(), track.getYear());
            }
        });
        genreCol.setPrefWidth(100);

        // Colonna Anno
        TableColumn<Track, Integer> yearCol = new TableColumn<>("Anno");
        yearCol.setCellValueFactory(new PropertyValueFactory<>("year"));
        yearCol.setCellFactory(createEditableCellFactory(new IntegerStringConverter()));
        yearCol.setOnEditCommit(event -> {
            Track track = event.getRowValue();
            if (editTrackListener != null) {
                editTrackListener.onEditTrack(track, track.getTitle(), track.getAuthor(), track.getDuration(),
                        track.getGenre(), event.getNewValue());
            }
        });
        yearCol.setPrefWidth(80);

        // Colonna Tag: 3 pulsanti toggle dei VisualTag, identici al catalogo.
        // Le tracce sono istanze condivise col catalogo, quindi un toggle qui si
        // riflette automaticamente anche nel catalogo (e viceversa).
        TableColumn<Track, Void> tagCol = new TableColumn<>("Tag");
        tagCol.setPrefWidth(150);
        tagCol.setResizable(false);
        tagCol.setSortable(false);
        tagCol.setCellFactory(col -> new TableCell<>() {
            private final Button favoriteBtn = new Button(TagButtonStyler.glyph(VisualTag.FAVORITE));
            private final Button explicitBtn = new Button(TagButtonStyler.glyph(VisualTag.EXPLICIT));
            private final Button newReleaseBtn = new Button(TagButtonStyler.glyph(VisualTag.NEW_RELEASE));
            private final HBox box = new HBox(6, favoriteBtn, explicitBtn, newReleaseBtn);

            {
                box.setAlignment(javafx.geometry.Pos.CENTER);
                wireTagButton(favoriteBtn, VisualTag.FAVORITE);
                wireTagButton(explicitBtn, VisualTag.EXPLICIT);
                wireTagButton(newReleaseBtn, VisualTag.NEW_RELEASE);
            }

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
            protected void updateItem(Void item, boolean empty) {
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
                Set<VisualTag> tags = getTableView().getItems().get(idx).getTags();
                TagButtonStyler.apply(favoriteBtn, VisualTag.FAVORITE, tags.contains(VisualTag.FAVORITE));
                TagButtonStyler.apply(explicitBtn, VisualTag.EXPLICIT, tags.contains(VisualTag.EXPLICIT));
                TagButtonStyler.apply(newReleaseBtn, VisualTag.NEW_RELEASE, tags.contains(VisualTag.NEW_RELEASE));
                setGraphic(box);
            }
        });

        TableColumn<Track, Void> removeCol = new TableColumn<>("Azioni");
        removeCol.setPrefWidth(100);
        removeCol.setResizable(false);
        removeCol.setSortable(false);
        removeCol.setCellFactory(col -> new TableCell<>() {
            private final Button loopBtn = new Button("\uD83D\uDD02");
            private final Button removeBtn = new Button("×");
            private final HBox box = new HBox(6, loopBtn, removeBtn);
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
                        loopTrackListener.onLoopTrack(getTableView().getItems().get(idx));
                    }
                });

                // Stile bottone Remove
                removeBtn.setStyle(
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
                HoverEffect.apply(removeBtn, "#e74c3c", "#c0392b");
                removeBtn.setOnAction(event -> {
                    int idx = getIndex();
                    if (idx >= 0 && idx < getTableView().getItems().size() && removeTrackListener != null) {
                        removeTrackListener.onRemoveTrack(getTableView().getItems().get(idx));
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().addAll(playCol, titleCol, authorCol, durationCol, genreCol, yearCol, tagCol, removeCol);
        table.setEditable(true);

        return table;
    }

    /**
     * Registra il listener per il pulsante di aggiunta tracce.
     *
     * @param listener il listener
     */
    public void setAddTracksListener(AddTracksListener listener) {
        this.addTracksListener = listener;
    }

    /**
     * Registra il listener per la rimozione di una traccia dalla playlist.
     *
     * @param listener il listener
     */
    public void setRemoveTrackListener(RemoveTrackListener listener) {
        this.removeTrackListener = listener;
    }

    /**
     * Applica lo stile di default a una riga della tabella (Playlist),
     * ripristinando l'evidenziazione se la traccia è in riproduzione.
     *
     * @param row la riga della tabella
     */
    private void applyDefaultStyle(javafx.scene.control.TableRow<Track> row) {
        Track track = row.getItem();
        if (track == null || row.isEmpty()) {
            row.setStyle("");
        } else {
            boolean isPlayingHere = isPlaybackSource && playbackContext != null
                    && playbackContext.getCurrentTrack() != null
                    && playbackContext.getCurrentTrack().getTitle().equals(track.getTitle())
                    && playbackContext.getCurrentTrack().getAuthor().equals(track.getAuthor());
            if (isPlayingHere) {
                row.setStyle("-fx-control-inner-background: #d6eaf8; -fx-background-color: #d6eaf8;");
            } else {
                row.setStyle("");
            }
        }
    }

    /**
     * Interfaccia per il listener di aggiunta tracce.
     */
    public interface AddTracksListener {
        void onAddTracks();
    }

    /**
     * Interfaccia per il listener di rimozione traccia dalla playlist.
     */
    public interface RemoveTrackListener {
        void onRemoveTrack(Track track);
    }

    /**
     * Interfaccia per il listener di riordinamento traccia.
     */
    public interface ReorderTrackListener {
        void onReorderTrack(int fromIndex, int toIndex);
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
     * Listener per l'aggiunta/rimozione di un {@link VisualTag} dai pulsanti-tag
     * di una traccia nella playlist.
     *
     * <p>Canale View → Controller (Passive View): la View notifica solo traccia,
     * tag e nuovo stato; il Controller aggiorna il Model. Dato che le tracce sono
     * condivise col catalogo, la modifica si propaga automaticamente ad esso.</p>
     */
    public interface TagToggleListener {
        /**
         * Notifica il toggle di un tag su una traccia della playlist.
         *
         * @param track    la traccia interessata
         * @param tag      il tag selezionato/deselezionato
         * @param selected {@code true} se il tag va aggiunto, {@code false} se rimosso
         */
        void onTagToggle(Track track, VisualTag tag, boolean selected);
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
    public void setLoopTrackListener(LoopTrackListener listener) {
        this.loopTrackListener = listener;
    }

    /**
     * Registra il listener per la modifica della traccia.
     *
     * @param listener il listener
     */
    public void setEditTrackListener(EditTrackListener listener) {
        this.editTrackListener = listener;
    }

    /**
     * Registra il listener per il riordinamento di una traccia (drag and drop).
     *
     * @param listener il listener
     */
    public void setReorderTrackListener(ReorderTrackListener listener) {
        this.reorderTrackListener = listener;
    }

    /**
     * Registra il listener invocato quando l'utente fa toggle di un tag dai
     * pulsanti della colonna "Tag". Punto d'aggancio per il Controller
     * (pattern Passive View).
     *
     * @param listener il listener del controller
     */
    public void setTagToggleListener(TagToggleListener listener) {
        this.tagToggleListener = listener;
    }

    /**
     * Aggiorna visivamente la tabella in caso di errori di editing.
     */
    public void refreshTable() {
        if (playlistTable != null) {
            playlistTable.refresh();
        }
    }
}

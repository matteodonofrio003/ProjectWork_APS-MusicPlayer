package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.entities.Track;
import com.musicmanager.shared.TimeFormatter;
import com.musicmanager.view.observers.PlaybackObserver;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;


import javafx.scene.control.Label;

/**
 * Controller principale dell'applicazione Music Playlist Manager.
 * Gestisce la sidebar, la top bar e la bottom bar (player), e funge da
 * contenitore per le view centrali (Catalogo, Playlist).
 */
public class MainViewController implements PlaybackObserver {

    private static final Logger logger = LoggerFactory.getLogger(MainViewController.class);

    @FXML
    private Button btnHome;

    @FXML
    private Button btnCatalog;

    @FXML
    private ListView<String> playlistListView;

    @FXML
    private Button btnCreatePlaylist;

    @FXML
    private Button btnGeneratePlaylist;

    @FXML
    private Button btnUndo;

    @FXML
    private Button btnRedo;

    @FXML
    private BorderPane catalogContainer;

    // Player bottom bar bindings
    @FXML
    private Label lblCurrentTrackTitle;

    @FXML
    private Label lblCurrentTrackArtist;

    @FXML
    private Button btnPlayPause;

    @FXML
    private Button btnSkip;

    @FXML
    private Label lblCurrentTime;

    @FXML
    private Slider sliderProgress;

    @FXML
    private Label lblTotalDuration;

    @FXML
    private HBox playbackModeContainer;

    private TextField titleField;
    private TextField authorField;
    private TextField durationField;
    private TextField genreField;
    private TextField yearField;
    private Button submitButton;

    private SubmitTrackListener submitListener;
    private String activePlaylistName = null;

    private com.musicmanager.model.playback.state.PlaybackContext playbackContext;
    private Runnable onPlayPauseClick;
    private Runnable onSkipClick;
    private String stylesheetUrl;

    @FXML
    public void initialize() {
        logger.debug("MainViewController correttamente istanziato");
        if (btnPlayPause != null) {
            btnPlayPause.setOnAction(event -> {
                if (onPlayPauseClick != null) {
                    onPlayPauseClick.run();
                }
            });
        }
        if (btnSkip != null) {
            btnSkip.setOnAction(event -> {
                if (onSkipClick != null) {
                    onSkipClick.run();
                }
            });
        }
        if (sliderProgress != null) {
            sliderProgress.setOnMouseReleased(event -> {
                if (playbackContext != null && playbackContext.getCurrentTrack() != null) {
                    double percentage = sliderProgress.getValue();
                    int targetSecond = (int) (percentage / 100.0 * playbackContext.getCurrentTrack().getDuration());
                    playbackContext.seekTo(targetSecond);
                }
            });
            sliderProgress.valueProperty().addListener((obs, oldVal, newVal) -> {
                if ((sliderProgress.isPressed() || sliderProgress.isValueChanging()) 
                        && playbackContext != null && playbackContext.getCurrentTrack() != null) {
                    int previewSecond = (int) (newVal.doubleValue() / 100.0 * playbackContext.getCurrentTrack().getDuration());
                    lblCurrentTime.setText(TimeFormatter.formatMinutesSeconds(previewSecond));
                }
            });
        }
    }

    /**
     * Imposta il contesto di riproduzione per permettere al player in basso
     * di interrogare lo stato della traccia corrente.
     *
     * @param context il contesto di riproduzione
     */
    public void setPlaybackContext(com.musicmanager.model.playback.state.PlaybackContext context) {
        this.playbackContext = context;
    }

    /**
     * Registra il listener per il pulsante Play/Pausa nella bottom bar.
     *
     * @param listener il listener
     */
    public void setOnPlayPauseClickListener(Runnable listener) {
        this.onPlayPauseClick = listener;
    }

    /**
     * Registra il listener per il pulsante Skip nella bottom bar.
     *
     * @param listener il listener
     */
    public void setOnSkipClickListener(Runnable listener) {
        this.onSkipClick = listener;
    }

    /**
     * Aggiorna la bottom bar in reazione ai cambiamenti di traccia e tempo
     * spinti dal Model (Observer pattern).
     *
     * @param track la traccia corrente
     * @param time  il tempo di riproduzione corrente
     */
    @Override
    public void update(Track track, int time) {
        Platform.runLater(() -> {
            if (track == null) {
                lblCurrentTrackTitle.setText("Nessun brano in riproduzione");
                lblCurrentTrackArtist.setText("-");
                btnPlayPause.setText("▶");
                if (btnSkip != null) btnSkip.setDisable(true);
                lblCurrentTime.setText("00:00");
                lblTotalDuration.setText("00:00");
                sliderProgress.setValue(0);
                sliderProgress.setDisable(true);
            } else {
                lblCurrentTrackTitle.setText(track.getTitle());
                lblCurrentTrackArtist.setText(track.getAuthor());
                
                boolean isPlaying = false;
                if (playbackContext != null) {
                    isPlaying = playbackContext.getState() instanceof com.musicmanager.model.playback.state.PlayingState;
                }
                btnPlayPause.setText(isPlaying ? "⏸" : "▶");
                btnPlayPause.getStyleClass().remove("playing");
                if (isPlaying) {
                    btnPlayPause.getStyleClass().add("playing");
                }
                
                if (btnSkip != null) btnSkip.setDisable(false);
                
                lblCurrentTime.setText(TimeFormatter.formatMinutesSeconds(time));
                lblTotalDuration.setText(TimeFormatter.formatMinutesSeconds(track.getDuration()));
                
                sliderProgress.setDisable(false);
                if (!sliderProgress.isPressed() && !sliderProgress.isValueChanging()) {
                    if (track.getDuration() > 0) {
                        double progress = ((double) time / track.getDuration()) * 100.0;
                        sliderProgress.setValue(progress);
                    } else {
                        sliderProgress.setValue(0);
                    }
                }
            }
        });
    }

    public String getTitleInput() { return titleField != null ? titleField.getText() : ""; }
    public String getAuthorInput() { return authorField != null ? authorField.getText() : ""; }
    public String getDurationInput() { return durationField != null ? durationField.getText() : ""; }
    public String getGenreInput() { return genreField != null ? genreField.getText() : ""; }
    public String getYearInput() { return yearField != null ? yearField.getText() : ""; }

    public void clearFields() {
        if (titleField != null) titleField.clear();
        if (authorField != null) authorField.clear();
        if (durationField != null) durationField.clear();
        if (genreField != null) genreField.clear();
        if (yearField != null) yearField.clear();
    }

    public void injectFormFields(TextField titleField, TextField authorField, 
                                 TextField durationField, TextField genreField, 
                                 TextField yearField, Button submitButton) {
        this.titleField = titleField;
        this.authorField = authorField;
        this.durationField = durationField;
        this.genreField = genreField;
        this.yearField = yearField;
        this.submitButton = submitButton;
        logger.debug("Form fields iniettati da AddTrackView");
        // Collega immediatamente l'action event al nuovo bottone iniettato
        if (this.submitButton != null && this.submitListener != null) {
            this.submitButton.setOnAction(event -> submitListener.onSubmit());
        }
    }

    public void setSubmitListener(SubmitTrackListener listener) {
        this.submitListener = listener;
        if (this.submitButton != null && this.submitListener != null) {
            this.submitButton.setOnAction(event -> {
                logger.debug("Pulsante inserisci traccia cliccato!");
                if (submitListener != null) {
                    submitListener.onSubmit();
                }
            });
        }
    }

    public void setView(Parent viewNode) {
        if (catalogContainer != null && viewNode != null) {
            catalogContainer.setCenter(viewNode);
        }
    }

    public void setNavigationListeners(Runnable onHomeClick, Runnable onCatalogClick) {
        if (btnHome != null) btnHome.setOnAction(event -> { if (onHomeClick != null) onHomeClick.run(); });
        if (btnCatalog != null) btnCatalog.setOnAction(event -> { if (onCatalogClick != null) onCatalogClick.run(); });
    }

    /**
     * Restituisce il contenitore per i controlli di modalità di riproduzione.
     * Il Bootstrapper lo usa per inserirvi programmaticamente la
     * {@link com.musicmanager.view.PlaybackControlsView}.
     *
     * @return l'HBox contenitore, oppure {@code null} se il nodo FXML non è stato caricato
     */
    public HBox getPlaybackModeContainer() {
        return playbackModeContainer;
    }

    /**
     * Registra gli handler dei pulsanti Undo/Redo della sidebar, che il
     * Bootstrapper collega al {@code CommandManager} (US-16).
     *
     * @param onUndo azione da eseguire al click su "Annulla"
     * @param onRedo azione da eseguire al click su "Ripristina"
     */
    public void setUndoRedoListeners(Runnable onUndo, Runnable onRedo) {
        if (btnUndo != null) {
            btnUndo.setOnAction(event -> { if (onUndo != null) onUndo.run(); });
        }
        if (btnRedo != null) {
            btnRedo.setOnAction(event -> { if (onRedo != null) onRedo.run(); });
        }
    }

    /**
     * Abilita o disabilita i pulsanti Undo/Redo in base alla disponibilità di
     * comandi nelle rispettive cronologie del {@code CommandManager}.
     *
     * @param canUndo {@code true} se esiste un comando annullabile
     * @param canRedo {@code true} se esiste un comando ripristinabile
     */
    public void updateUndoRedoState(boolean canUndo, boolean canRedo) {
        if (btnUndo != null) btnUndo.setDisable(!canUndo);
        if (btnRedo != null) btnRedo.setDisable(!canRedo);
    }

    public void setCreatePlaylistListener(Runnable onCreatePlaylist) {
        if (btnCreatePlaylist != null) {
            btnCreatePlaylist.setOnAction(event -> { if (onCreatePlaylist != null) onCreatePlaylist.run(); });
        }
    }

    /**
     * Registra il listener per il pulsante di generazione automatica playlist.
     *
     * @param onGeneratePlaylist il listener da eseguire al click del tasto
     */
    public void setGeneratePlaylistListener(Runnable onGeneratePlaylist) {
        if (btnGeneratePlaylist != null) {
            btnGeneratePlaylist.setOnAction(event -> { if (onGeneratePlaylist != null) onGeneratePlaylist.run(); });
        }
    }

    /**
     * Aggiorna la lista delle playlist nella sidebar.
     * Applica una CellFactory che evidenzia la playlist attualmente attiva.
     *
     * @param playlistNames la lista dei nomi delle playlist da visualizzare
     */
    public void updatePlaylists(List<String> playlistNames) {
        if (playlistListView != null && playlistNames != null) {
            playlistListView.getItems().setAll(playlistNames);
            playlistListView.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().remove("active-playlist");
                    if (empty || item == null) {
                        setText(null);
                    } else {
                        setText(item);
                        if (item.equals(activePlaylistName)) {
                            if (!getStyleClass().contains("active-playlist")) {
                                getStyleClass().add("active-playlist");
                            }
                        }
                    }
                }
            });
        }
    }

    /**
     * Imposta la playlist attiva evidenziandola nella sidebar.
     *
     * @param playlistName il nome della playlist da evidenziare, o {@code null} per deselezionare
     */
    public void setActivePlaylist(String playlistName) {
        this.activePlaylistName = playlistName;
        if (playlistListView != null) {
            playlistListView.refresh();
        }
    }

    /**
     * Deseleziona la playlist attiva, rimuovendo l'evidenziazione dalla sidebar.
     */
    public void clearActivePlaylist() {
        setActivePlaylist(null);
    }

    public void setPlaylistSelectionListener(PlaylistSelectionListener listener) {
        if (playlistListView != null) {
            playlistListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && listener != null) {
                    logger.debug("Playlist selezionata dalla sidebar: {}", newVal);
                    listener.onPlaylistSelected(newVal);
                    
                    // FORZATURA: Resetta la selezione in modo asincrono, così la voce torna 
                    // cliccabile anche se l'utente va in Home e poi riclicca sulla stessa.
                    javafx.application.Platform.runLater(() -> {
                        playlistListView.getSelectionModel().clearSelection();
                    });
                }
            });
        }
    }

    public void showMessage(String message, String title) {
        showAlert(Alert.AlertType.INFORMATION, message, title);
    }

    public void showError(String message, String title) {
        showAlert(Alert.AlertType.ERROR, message, title);
    }

    /**
     * Mostra un {@link Alert} del tipo indicato applicando il foglio di stile
     * dell'applicazione, se disponibile. Centralizza la costruzione condivisa da
     * {@link #showMessage(String, String)} e {@link #showError(String, String)}
     * (principio DRY).
     *
     * @param type    il tipo di alert (informazione, errore, ...)
     * @param message il messaggio da mostrare
     * @param title   il titolo della finestra di dialogo
     */
    private void showAlert(Alert.AlertType type, String message, String title) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        if (stylesheetUrl != null) {
            alert.getDialogPane().getStylesheets().add(stylesheetUrl);
        }
        alert.showAndWait();
    }

    /**
     * Imposta l'URL del foglio di stile da applicare ai dialog (Alert)
     * mostrati da questa view, così che seguano la palette dell'applicazione.
     *
     * @param url l'URL esterno del foglio di stile
     */
    public void setStylesheetUrl(String url) {
        this.stylesheetUrl = url;
    }

    public interface SubmitTrackListener { void onSubmit(); }
    public interface PlaylistSelectionListener { void onPlaylistSelected(String playlistName); }
}
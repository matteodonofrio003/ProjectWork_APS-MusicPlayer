package com.musicmanager.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.command.AddPlaylistCommand;
import com.musicmanager.command.AddTrackCommand;
import com.musicmanager.command.Command;
import com.musicmanager.command.CommandManager;
import com.musicmanager.command.RemovePlaylistCommand;
import com.musicmanager.command.RemoveTrackCommand;
import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.view.PlaybackControlsView;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

public class Bootstrapper {

    private static final Logger logger = LoggerFactory.getLogger(Bootstrapper.class);

    /** Numero di tracce assegnate alla playlist demo "My Playlist" al boot. */
    private static final int DEMO_PLAYLIST_TRACK_COUNT = 3;

    private final Catalog catalog;
    private final CatalogModelAdapter model;
    private final PlaylistManager playlistManager;

    /** History centrale dei comandi per il supporto Undo/Redo (US-16). */
    private final CommandManager commandManager = new CommandManager();
    
    private MainViewController mainViewController;
    private TrackCatalogViewController catalogViewController;
    private PlaylistViewController playlistViewController;
    
    // Radici memorizzate per evitare ricaricamenti FXML distruttivi
    private Parent catalogRoot;
    private Parent playlistRoot;
    private Parent homeRoot;
    private Parent addTrackRoot;
    
    private String activePlaylistName;

    public Bootstrapper() {
        this.catalog = new Catalog();
        this.playlistManager = new PlaylistManager();
        // Passiamo lo stesso playlistManager all'adapter
        this.model = new CatalogModelAdapter(catalog, playlistManager);
    }

    public void start(Stage primaryStage) throws IOException {
        logger.info("Inizializzazione applicazione...");

        // 1. Carica MainView fissa
        FXMLLoader mainLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/MainView.fxml"));
        Parent mainRoot = mainLoader.load();
        mainViewController = mainLoader.getController();

        // 2. Carica in cache TrackCatalogView
        FXMLLoader catalogLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/TrackCatalogView.fxml"));
        catalogRoot = catalogLoader.load();
        catalogViewController = catalogLoader.getController();

        // 3. Carica in cache PlaylistView
        FXMLLoader playlistLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/PlaylistView.fxml"));
        playlistRoot = playlistLoader.load();
        playlistViewController = playlistLoader.getController();

        // 4. Carica in cache HomeView
        FXMLLoader homeLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/HomeView.fxml"));
        homeRoot = homeLoader.load();

        // 5. Carica in cache AddTrackView
        FXMLLoader addTrackLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/AddTrackView.fxml"));
        addTrackRoot = addTrackLoader.load();

        // Registra l'observer per l'aggiornamento automatico in tempo reale
        model.addObserver(catalogViewController);

        // Cablaggio del player e degli observer di playback
        mainViewController.setPlaybackContext(model.getPlaybackContext());
        model.getPlaybackContext().addObserver(mainViewController);
        
        catalogViewController.setPlaybackContext(model.getPlaybackContext());
        model.getPlaybackContext().addObserver(catalogViewController);

        playlistViewController.setPlaybackContext(model.getPlaybackContext());
        model.getPlaybackContext().addObserver(playlistViewController);

        mainViewController.setOnPlayPauseClickListener(() -> {
            com.musicmanager.model.playback.state.PlaybackContext pbCtx = model.getPlaybackContext();
            if (pbCtx.getCurrentTrack() != null) {
                if (pbCtx.getState() instanceof com.musicmanager.model.playback.state.PlayingState) {
                    pbCtx.pause();
                } else if (pbCtx.getState() instanceof com.musicmanager.model.playback.state.PausedState) {
                    pbCtx.play();
                }
            }
        });

        // Handler per riproduzione da catalogo
        catalogViewController.addPlayTrackListener(track -> {
            if (track != null) {
                catalogViewController.setIsPlaybackSource(true);
                playlistViewController.setIsPlaybackSource(false);
                com.musicmanager.model.playback.state.PlaybackContext pbCtx = model.getPlaybackContext();
                Track currentlyPlaying = pbCtx.getCurrentTrack();
                if (currentlyPlaying != null && currentlyPlaying.getTitle().equals(track.getTitle()) && currentlyPlaying.getAuthor().equals(track.getAuthor())) {
                    if (pbCtx.getState() instanceof com.musicmanager.model.playback.state.PlayingState) {
                        pbCtx.pause();
                    } else {
                        pbCtx.play();
                    }
                } else {
                    pbCtx.loadContext(model.getAllTracks(), track);
                    pbCtx.play();
                }
            }
        });

        // Handler per riproduzione da playlist
        playlistViewController.setPlayTrackListener(track -> {
            if (track != null) {
                playlistViewController.setIsPlaybackSource(true);
                catalogViewController.setIsPlaybackSource(false);
                com.musicmanager.model.playback.state.PlaybackContext pbCtx = model.getPlaybackContext();
                Track currentlyPlaying = pbCtx.getCurrentTrack();
                if (currentlyPlaying != null && currentlyPlaying.getTitle().equals(track.getTitle()) && currentlyPlaying.getAuthor().equals(track.getAuthor())) {
                    if (pbCtx.getState() instanceof com.musicmanager.model.playback.state.PlayingState) {
                        pbCtx.pause();
                    } else {
                        pbCtx.play();
                    }
                } else {
                    if (activePlaylistName != null) {
                        List<Track> tracks = model.getTracksFromPlaylist(activePlaylistName);
                        pbCtx.loadContext(tracks, track);
                    } else {
                        pbCtx.loadTrack(track);
                    }
                    pbCtx.play();
                }
            }
        });

        // Handler eliminazione traccia
        catalogViewController.addRemoveTrackListener(track -> {
            if (track != null) {
                boolean confirmed = showConfirmDialog(
                    "Sei sicuro di voler rimuovere la traccia: " + track.getTitle() + "?",
                    "Conferma Rimozione"
                );
                if (confirmed) {
                    executeTracked(new RemoveTrackCommand(model, track, null));
                }
            }
        });

        // Handler modifica traccia
        catalogViewController.setEditTrackListener((oldTrack, title, author, duration, genre, year) -> {
            try {
                model.updateTrack(oldTrack, title, author, duration, genre, year);
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore Modifica Traccia");
                catalogViewController.getTrackTable().refresh(); // Ripristina il valore precedente visivamente
            }
        });

        seedDemoData();

        // Collega i pulsanti della Sidebar
        mainViewController.setNavigationListeners(
            () -> { mainViewController.clearActivePlaylist(); mainViewController.setView(homeRoot); },
            () -> { mainViewController.clearActivePlaylist(); showCatalogView(); }
        );

        // Inizializzazione unificata della logica di riproduzione.
        // Crea il PlaybackEngine (Context Strategy + Subject Observer), la
        // PlaybackControlsView (bottoni Sequential/Shuffle/Loop) e il
        // PlaybackController che li collega al PlaybackContext (pattern State).
        PlaybackEngine playbackEngine = model.getPlaybackEngine();
        PlaybackControlsView playbackControlsView = new PlaybackControlsView();
        PlaybackController playbackController = new PlaybackController(
                playbackEngine, playbackControlsView, model.getPlaybackContext());

        // Inserisce i controlli di modalità nella bottom bar via lo slot FXML.
        javafx.scene.layout.HBox modeContainer = mainViewController.getPlaybackModeContainer();
        if (modeContainer != null) {
            modeContainer.getChildren().add(playbackControlsView);
        }

        // Handler per modifica traccia dalla playlist
        playlistViewController.setEditTrackListener((oldTrack, title, author, duration, genre, year) -> {
            try {
                model.updateTrack(oldTrack, title, author, duration, genre, year);
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore Modifica Traccia");
                playlistViewController.refreshTable();
            }
        });

        // Collega lo skip all'interfaccia grafica.
        mainViewController.setOnSkipClickListener(() -> playbackController.handleSkip());

        // Collega il listener del loop traccia per la colonna azioni delle tabelle
        catalogViewController.addLoopTrackListener(track -> playbackController.handleLoopSingleTrack(track));
        playlistViewController.setLoopTrackListener(track -> playbackController.handleLoopSingleTrack(track));

        mainViewController.setCreatePlaylistListener(this::handleCreatePlaylist);

        // Collega i pulsanti Undo/Redo della sidebar al CommandManager (US-16)
        mainViewController.setUndoRedoListeners(this::onUndo, this::onRedo);
        updateUndoRedoButtons();

        updatePlaylistsDisplay();

        // Mostra la Home all'avvio
        mainViewController.setView(homeRoot);

        Scene scene = new Scene(mainRoot, 900, 700);

        // Scorciatoie da tastiera Undo/Redo (US-16): Ctrl+Z, Ctrl+Y, Ctrl+Shift+Z
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN), this::onUndo);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN), this::onRedo);
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN), this::onRedo);

        primaryStage.setTitle("Music Playlist Manager");
        primaryStage.setScene(scene);
        primaryStage.show();

        logger.info("Applicazione avviata correttamente.");
    }

    private void showCatalogView() {
        BorderPane catalogLayout = new BorderPane();
        HBox topBar = new HBox(10);
        topBar.setStyle("-fx-padding: 10; -fx-alignment: center-left; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
        
        Button btnAddTrack = new Button("➕ Aggiungi Traccia");
        btnAddTrack.setStyle("-fx-font-size: 12; -fx-padding: 8;");
        btnAddTrack.setOnAction(event -> showAddTrackForm());
        topBar.getChildren().add(btnAddTrack);
        
        catalogLayout.setTop(topBar);
        catalogLayout.setCenter(catalogViewController.getTrackTable());
        
        mainViewController.setView(catalogLayout);
    }

    private void showAddTrackForm() {
        mainViewController.setSubmitListener(new AddTrackHandler());

        javafx.scene.control.TextField titleField = (javafx.scene.control.TextField) addTrackRoot.lookup("#titleField");
        javafx.scene.control.TextField authorField = (javafx.scene.control.TextField) addTrackRoot.lookup("#authorField");
        javafx.scene.control.TextField durationField = (javafx.scene.control.TextField) addTrackRoot.lookup("#durationField");
        javafx.scene.control.TextField genreField = (javafx.scene.control.TextField) addTrackRoot.lookup("#genreField");
        javafx.scene.control.TextField yearField = (javafx.scene.control.TextField) addTrackRoot.lookup("#yearField");
        javafx.scene.control.Button submitButton = (javafx.scene.control.Button) addTrackRoot.lookup("#submitButton");
        
        javafx.scene.control.Button btnCancel = (javafx.scene.control.Button) addTrackRoot.lookup("#btnCancel");
        if (btnCancel != null) {
            btnCancel.setOnAction(event -> {
                mainViewController.clearFields();
                showCatalogView();
            });
        }
        
        mainViewController.injectFormFields(titleField, authorField, durationField, genreField, yearField, submitButton);
        mainViewController.setView(addTrackRoot);
        
    }

    /**
     * Inizializza la sidebar delle playlist: popola la lista e registra (una
     * sola volta) il listener di selezione. Da invocare in fase di avvio.
     */
    private void updatePlaylistsDisplay() {
        refreshPlaylistsList();
        mainViewController.setPlaylistSelectionListener(this::showPlaylistView);
    }

    /**
     * Aggiorna soltanto l'elenco delle playlist nella sidebar, senza
     * ri-registrare il listener di selezione. Riflette in tempo reale le
     * creazioni ed eliminazioni di playlist, comprese quelle dovute a Undo/Redo.
     */
    private void refreshPlaylistsList() {
        List<String> playlistNames = playlistManager.getAllPlaylists()
            .stream()
            .map(p -> p.getName())
            .collect(Collectors.toList());
        mainViewController.updatePlaylists(playlistNames);
    }

    private void handleCreatePlaylist() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Crea Nuova Playlist");
        dialog.setHeaderText(null);
        dialog.setContentText("Nome della nuova playlist:");
        
        Optional<String> result = dialog.showAndWait();
        result.ifPresent(playlistName -> {
            try {
                executeTracked(new AddPlaylistCommand(model, playlistName));
                refreshPlaylistsList();
                mainViewController.showMessage("Playlist '" + playlistName + "' creata con successo!", "Successo");
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore Creazione Playlist");
            }
        });
    }

    private void showPlaylistView(String playlistName) {
        this.activePlaylistName = playlistName;
        mainViewController.setActivePlaylist(playlistName);
        playlistViewController.setPlaylistName(playlistName);
        List<Track> playlistTracks = model.getTracksFromPlaylist(playlistName);
        playlistViewController.displayPlaylistTracks(playlistTracks);

        playlistViewController.setPlayPlaylistListener(() -> {
            List<Track> tracks = model.getTracksFromPlaylist(playlistName);
            if (tracks != null && !tracks.isEmpty()) {
                playlistViewController.setIsPlaybackSource(true);
                catalogViewController.setIsPlaybackSource(false);
                com.musicmanager.model.playback.state.PlaybackContext pbCtx = model.getPlaybackContext();
                pbCtx.loadPlaylist(tracks);
                pbCtx.play();
            } else {
                mainViewController.showError("La playlist è vuota.", "Errore Riproduzione");
            }
        });

        playlistViewController.setAddTracksListener(() -> showCatalogForPlaylistSelection(playlistName));

        playlistViewController.setRemoveTrackListener(track -> {
            boolean confirmed = showConfirmDialog(
                "Rimuovere \"" + track.getTitle() + "\" dalla playlist?",
                "Conferma Rimozione"
            );
            if (confirmed) {
                try {
                    executeTracked(new RemoveTrackCommand(model, track, playlistName));
                    showPlaylistView(playlistName);
                } catch (IllegalArgumentException ex) {
                    mainViewController.showError(ex.getMessage(), "Errore Rimozione");
                }
            }
        });

        playlistViewController.setDeletePlaylistListener(() -> handleDeletePlaylist(playlistName));

        mainViewController.setView(playlistRoot);
    }

    /**
     * Handler dell'evento di eliminazione playlist: mostra il dialogo di
     * conferma e, in caso positivo, esegue un {@link RemovePlaylistCommand}
     * registrandolo nel {@link CommandManager}, così che l'eliminazione sia
     * annullabile (US-17). Dopo l'eliminazione, aggiorna la sidebar e torna
     * alla Home.
     *
     * @param playlistName il nome della playlist da eliminare
     */
    private void handleDeletePlaylist(String playlistName) {
        boolean confirmed = showConfirmDialog(
            "Eliminare definitivamente la playlist \"" + playlistName + "\"?",
            "Conferma Eliminazione Playlist"
        );
        if (!confirmed) {
            return;
        }
        try {
            executeTracked(new RemovePlaylistCommand(model, playlistName));
            mainViewController.clearActivePlaylist();
            refreshPlaylistsList();
            mainViewController.setView(homeRoot);
            mainViewController.showMessage(
                "Playlist \"" + playlistName + "\" eliminata.",
                "Eliminazione Completata"
            );
        } catch (IllegalArgumentException ex) {
            mainViewController.showError(ex.getMessage(), "Errore Eliminazione Playlist");
        }
    }

    private void showCatalogForPlaylistSelection(String playlistName) {
        catalogViewController.displayTracks(model.getAllTracks());
        catalogViewController.enableMultiSelectMode();
        
        BorderPane catalogLayout = new BorderPane();
        HBox topBar = new HBox(10);
        topBar.setStyle("-fx-padding: 10; -fx-alignment: center-left; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
        
        Button btnConfirmAdd = new Button("✓ Conferma aggiunta alla playlist: " + playlistName);
        btnConfirmAdd.setStyle("-fx-font-size: 12; -fx-padding: 8;");
        topBar.getChildren().add(btnConfirmAdd);
        
        catalogLayout.setTop(topBar);
        catalogLayout.setCenter(catalogViewController.getTrackTable());
        mainViewController.setView(catalogLayout);
        
        btnConfirmAdd.setOnAction(event -> {
            List<Track> selectedTracks = catalogViewController.getSelectedTracks();
            if (selectedTracks.isEmpty()) {
                mainViewController.showError("Seleziona almeno una traccia da aggiungere", "Avviso");
            } else {
                // Partiziona in tracce da aggiungere e duplicati già presenti,
                // così ogni inserimento valido diventa un comando annullabile (US-16).
                List<Track> current = model.getTracksFromPlaylist(playlistName);
                List<Track> ignored = new ArrayList<>();
                for (Track track : selectedTracks) {
                    if (track == null) {
                        continue;
                    }
                    if (current.contains(track)) {
                        ignored.add(track);
                    } else {
                        executeTracked(new AddTrackCommand(model, track, playlistName));
                    }
                }
                showPlaylistView(playlistName);

                if (!ignored.isEmpty()) {
                    StringBuilder duplicateList = new StringBuilder();
                    for (Track track : ignored) {
                        if (track != null) {
                            duplicateList.append("• ").append(track.getTitle()).append(" — ").append(track.getAuthor()).append("\n");
                        }
                    }
                    mainViewController.showMessage(
                        "Attenzione: Le seguenti tracce erano già presenti nella playlist:\n" + duplicateList.toString(),
                        "Avviso Duplicati"
                    );
                } else {
                    mainViewController.showMessage("Tracce aggiunte con successo alla playlist!", "Successo");
                }
            }
        });
    }

    private void seedDemoData() {
        model.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        model.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
        model.addTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991);
        model.addTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
        model.addTrack("Hotel California", "Eagles", 390, "Rock", 1976);
        model.addTrack("Like a Rolling Stone", "Bob Dylan", 369, "Folk Rock", 1965);
        model.addTrack("Hey Jude", "The Beatles", 431, "Rock", 1968);
    
        model.createPlaylist("My Playlist");
        model.createPlaylist("Rock Classics");
        
        List<Track> allTracks = model.getAllTracks();

        if (allTracks.size() >= DEMO_PLAYLIST_TRACK_COUNT) {
            model.addTracksToPlaylist("My Playlist", allTracks.subList(0, DEMO_PLAYLIST_TRACK_COUNT));
        }
        for (Track track : allTracks) {
            if (track.getGenre().equalsIgnoreCase("Rock")) {
                model.addTracksToPlaylist("Rock Classics", List.of(track));
            }
        }

        model.createPlaylist("Empty playlist");
    }

    /**
     * Esegue un comando tramite il {@link CommandManager} (registrandolo nella
     * cronologia di Undo) e aggiorna lo stato dei pulsanti Undo/Redo.
     *
     * <p>Eventuali eccezioni di validazione sollevate da {@code execute()} si
     * propagano al chiamante, che le gestisce mostrando il relativo errore; in
     * tal caso il comando non viene registrato.</p>
     *
     * @param command il comando da eseguire
     */
    private void executeTracked(Command command) {
        commandManager.executeCommand(command);
        updateUndoRedoButtons();
    }

    /**
     * Handler del pulsante/scorciatoia "Annulla": delega al CommandManager e,
     * se un comando è stato annullato, aggiorna le viste interessate.
     */
    private void onUndo() {
        if (commandManager.undo()) {
            refreshAfterCommand();
        }
    }

    /**
     * Handler del pulsante/scorciatoia "Ripristina": delega al CommandManager e,
     * se un comando è stato ripristinato, aggiorna le viste interessate.
     */
    private void onRedo() {
        if (commandManager.redo()) {
            refreshAfterCommand();
        }
    }

    /**
     * Riallinea la GUI dopo un Undo/Redo. La tabella del catalogo si aggiorna da
     * sé tramite l'Observer del Model; qui vengono riallineate la sidebar delle
     * playlist (per creazioni/eliminazioni annullate o ripristinate), la vista
     * della playlist attiva e lo stato dei pulsanti. Se la playlist attiva non
     * esiste più (es. redo della sua eliminazione), si torna alla Home per non
     * lasciare visibile una vista ormai priva di riscontro nel Model.
     */
    private void refreshAfterCommand() {
        refreshPlaylistsList();
        if (activePlaylistName != null) {
            if (model.getPlaylistByName(activePlaylistName) != null) {
                playlistViewController.displayPlaylistTracks(model.getTracksFromPlaylist(activePlaylistName));
            } else {
                activePlaylistName = null;
                mainViewController.clearActivePlaylist();
                mainViewController.setView(homeRoot);
            }
        }
        updateUndoRedoButtons();
    }

    /**
     * Aggiorna lo stato abilitato/disabilitato dei pulsanti Undo/Redo in base
     * alle cronologie del {@link CommandManager}.
     */
    private void updateUndoRedoButtons() {
        mainViewController.updateUndoRedoState(commandManager.canUndo(), commandManager.canRedo());
    }

    private boolean showConfirmDialog(String message, String title) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    public Parent getCatalogRoot() {
        return catalogRoot;
    }

    private class AddTrackHandler implements MainViewController.SubmitTrackListener {
        @Override
        public void onSubmit() {
            String title = mainViewController.getTitleInput();
            String author = mainViewController.getAuthorInput();
            String durationStr = mainViewController.getDurationInput();
            String genre = mainViewController.getGenreInput();
            String yearStr = mainViewController.getYearInput();

            try {
                int duration = Integer.parseInt(durationStr.trim());
                int year = Integer.parseInt(yearStr.trim());

                Track newTrack = model.createTrack(title, author, duration, genre, year);
                executeTracked(new AddTrackCommand(model, newTrack, null));
                mainViewController.showMessage("Traccia inserita con successo nel catalogo!", "Successo");
                mainViewController.clearFields();
                showCatalogView();
            } catch (NumberFormatException ex) {
                mainViewController.showError("Attenzione: Durata e Anno devono essere valori numerici interi.", "Errore di Formato");
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore di Validazione");
            }
        }
    }
}
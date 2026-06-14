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
import com.musicmanager.command.GeneratePlaylistCommand;
import com.musicmanager.command.RemovePlaylistCommand;
import com.musicmanager.command.RemoveTrackCommand;
import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.model.filter_strategies.GenreFilterStrategy;
import com.musicmanager.model.filter_strategies.TagFilterStrategy;
import com.musicmanager.model.filter_strategies.TrackFilterStrategy;
import com.musicmanager.model.filter_strategies.YearFilterStrategy;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.view.PlaybackControlsView;
import com.musicmanager.view.util.TagButtonStyler;

import javafx.scene.control.Dialog;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.TextInputDialog;
import javafx.application.Platform;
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
    private HomeViewController homeViewController;
    
    // Radici memorizzate per evitare ricaricamenti FXML distruttivi
    private Parent catalogRoot;
    private Parent playlistRoot;
    private Parent homeRoot;
    private Parent addTrackRoot;
    
    private String activePlaylistName;

    /** URL del foglio di stile, condiviso tra Scene e dialog. */
    private String stylesheetUrl;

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
        homeViewController = homeLoader.getController();

        // 5. Carica in cache AddTrackView
        FXMLLoader addTrackLoader = new FXMLLoader(getClass().getResource("/com/musicmanager/view/AddTrackView.fxml"));
        addTrackRoot = addTrackLoader.load();

        // Registra gli observer per l'aggiornamento automatico in tempo reale.
        // Anche la playlist è observer del catalogo: così un tag modificato nel
        // catalogo si riflette subito sulle tracce (condivise) mostrate qui.
        model.addObserver(catalogViewController);
        model.addObserver(playlistViewController);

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
                        com.musicmanager.model.entities.Playlist playlist = model.getPlaylistByName(activePlaylistName);
                        if (playlist != null) {
                            pbCtx.loadContext(playlist, track);
                        } else {
                            pbCtx.loadTrack(track);
                        }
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

        // Handler aggiunta/rimozione tag visivi (US-20): condiviso tra catalogo e
        // playlist. Valida l'input e delega al Model, che notifica gli observer;
        // entrambe le view si aggiornano passivamente tramite onCatalogUpdated().
        catalogViewController.addTagToggleListener(this::handleTagToggle);
        playlistViewController.setTagToggleListener(this::handleTagToggle);

        // Handler "Crea da Tag" (US-21 T21.2): la View notifica solo il tag scelto;
        // il Controller chiede il nome e delega la generazione al Model.
        catalogViewController.addGenerateFromTagListener(this::handleGenerateFromTag);

        seedDemoData();

        // Logica di aggiornamento Home Page
        Runnable updateHomeData = () -> {
            List<Track> topTracks = model.getStatisticsService().getTopTracks();
            List<com.musicmanager.model.entities.Playlist> topPlaylists = model.getStatisticsService().getTopPlaylists();

            List<String> topTracksStr = topTracks.stream()
                .map(t -> t.getTitle() + " - " + t.getAuthor() + " (" + t.getPlayCount() + " ascolti)")
                .collect(Collectors.toList());

            List<String> topPlaylistsStr = topPlaylists.stream()
                .map(p -> p.getName() + " (" + p.getPlayCount() + " ascolti)")
                .collect(Collectors.toList());

            homeViewController.updateTopTracks(topTracksStr);
            homeViewController.updateTopPlaylists(topPlaylistsStr);
        };

        // Registra l'observer per ricaricare la Home (silenziosamente) se i dati cambiano
        model.getStatisticsService().addObserver(() -> Platform.runLater(updateHomeData));

        Runnable showHome = () -> {
            mainViewController.clearActivePlaylist();
            updateHomeData.run();
            mainViewController.setView(homeRoot);
        };

        // Collega i pulsanti della Sidebar
        mainViewController.setNavigationListeners(
            showHome,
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
        mainViewController.setGeneratePlaylistListener(this::handleGeneratePlaylist);

        // Collega i pulsanti Undo/Redo della sidebar al CommandManager (US-16)
        mainViewController.setUndoRedoListeners(this::onUndo, this::onRedo);
        updateUndoRedoButtons();

        updatePlaylistsDisplay();

        // Mostra la Home all'avvio
        showHome.run();

        Scene scene = new Scene(mainRoot, 900, 700);
        stylesheetUrl = getClass().getResource("/com/musicmanager/view/app.css").toExternalForm();
        scene.getStylesheets().add(stylesheetUrl);
        mainViewController.setStylesheetUrl(stylesheetUrl);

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
        catalogLayout.getStyleClass().add("content-pane");
        HBox topBar = new HBox(10);
        topBar.getStyleClass().add("top-bar-sm");

        Button btnAddTrack = new Button("➕ Aggiungi Traccia");
        btnAddTrack.getStyleClass().add("btn-primary");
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
        styleDialog(dialog);
        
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

    /**
     * Handler per la generazione automatica di una playlist.
     *
     * <p>Flusso UX: l'utente sceglie il criterio di filtraggio (Genere, Anno o
     * Tag) tramite un {@link ChoiceDialog}, poi inserisce/seleziona il valore
     * specifico; il nome viene generato automaticamente.</p>
     *
     * <p>Il filtraggio è delegato al pattern Strategy tramite
     * {@link TrackFilterStrategy} e le sue implementazioni concrete
     * ({@link GenreFilterStrategy}, {@link YearFilterStrategy},
     * {@link TagFilterStrategy}).</p>
     */
    private void handleGeneratePlaylist() {
        // Step 1: scelta del criterio di filtraggio
        ChoiceDialog<String> criterionDialog = new ChoiceDialog<>("Genere", "Genere", "Anno", "Tag");
        criterionDialog.setTitle("Genera Playlist Automatica");
        criterionDialog.setHeaderText("Seleziona il criterio di filtraggio");
        criterionDialog.setContentText("Filtra per:");
        styleDialog(criterionDialog);

        Optional<String> criterionResult = criterionDialog.showAndWait();
        if (criterionResult.isEmpty()) {
            return; // L'utente ha annullato
        }

        String criterion = criterionResult.get();
        TrackFilterStrategy strategy;
        String playlistName;

        // Step 2: inserimento del valore specifico per il criterio scelto
        if ("Genere".equals(criterion)) {
            TextInputDialog genreDialog = new TextInputDialog();
            genreDialog.setTitle("Genera Playlist per Genere");
            genreDialog.setHeaderText(null);
            genreDialog.setContentText("Inserisci il genere musicale:");
            styleDialog(genreDialog);

            Optional<String> genreResult = genreDialog.showAndWait();
            if (genreResult.isEmpty() || genreResult.get().trim().isEmpty()) {
                return;
            }

            String genreValue = genreResult.get().trim();
            try {
                strategy = new GenreFilterStrategy(genreValue);
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore Genere");
                return;
            }
            playlistName = "La tua playlist " + genreValue;
        } else if ("Anno".equals(criterion)) {
            TextInputDialog yearDialog = new TextInputDialog();
            yearDialog.setTitle("Genera Playlist per Anno");
            yearDialog.setHeaderText(null);
            yearDialog.setContentText("Inserisci l'anno di pubblicazione:");
            styleDialog(yearDialog);

            Optional<String> yearResult = yearDialog.showAndWait();
            if (yearResult.isEmpty() || yearResult.get().trim().isEmpty()) {
                return;
            }

            int year;
            try {
                year = Integer.parseInt(yearResult.get().trim());
                strategy = new YearFilterStrategy(year);
            } catch (NumberFormatException ex) {
                mainViewController.showError(
                    "L'anno deve essere un valore numerico intero.", "Errore Formato");
                return;
            } catch (IllegalArgumentException ex) {
                mainViewController.showError(ex.getMessage(), "Errore Anno");
                return;
            }
            playlistName = "Il meglio del " + year;
        } else {
            // Step 2 (Tag): scelta del VisualTag con etichette leggibili,
            // riusando le label della View per coerenza con i pulsanti-tag.
            java.util.Map<String, VisualTag> tagByLabel = new java.util.LinkedHashMap<>();
            for (VisualTag t : VisualTag.values()) {
                tagByLabel.put(TagButtonStyler.label(t), t);
            }
            List<String> tagLabels = new java.util.ArrayList<>(tagByLabel.keySet());

            ChoiceDialog<String> tagDialog = new ChoiceDialog<>(tagLabels.get(0), tagLabels);
            tagDialog.setTitle("Genera Playlist per Tag");
            tagDialog.setHeaderText(null);
            tagDialog.setContentText("Seleziona il tag:");
            styleDialog(tagDialog);

            Optional<String> tagResult = tagDialog.showAndWait();
            if (tagResult.isEmpty()) {
                return;
            }

            VisualTag tag = tagByLabel.get(tagResult.get());
            strategy = new TagFilterStrategy(tag);
            playlistName = "Playlist " + tag.name();
        }

        // Step 3: generazione tramite il Model (Strategy Pattern), incapsulata in
        // un comando così da essere annullabile/ripristinabile (US-16).
        try {
            executeTracked(new GeneratePlaylistCommand(model, playlistName, strategy));
            updatePlaylistsDisplay();
            mainViewController.showMessage(
                "Playlist '" + playlistName + "' generata con successo!", "Successo");
        } catch (IllegalArgumentException ex) {
            mainViewController.showError(ex.getMessage(), "Errore Generazione Playlist");
        }
    }

    /**
     * Handler dell'azione "Crea da Tag" (US-21): genera una playlist con tutti
     * i brani marcati con il {@link VisualTag} indicato.
     *
     * <p>Flusso: chiede il nome (pre-compilato con un default sensato) tramite
     * {@link TextInputDialog}, istanzia una {@link TagFilterStrategy} e delega la
     * generazione a un {@link GeneratePlaylistCommand} eseguito tramite
     * {@link #executeTracked(Command)}, così che l'operazione sia annullabile
     * (US-16) riusando lo stesso percorso di {@link #handleGeneratePlaylist()}
     * (DRY). Gestisce l'annullamento del dialog e gli errori di generazione (nome
     * duplicato o nessun brano col tag). L'aggiornamento della sidebar avviene
     * tramite la stessa infrastruttura usata dagli altri handler di playlist
     * ({@link #updatePlaylistsDisplay()}).</p>
     *
     * @param tag il tag scelto come criterio; se {@code null} l'azione è ignorata
     */
    private void handleGenerateFromTag(VisualTag tag) {
        if (tag == null) {
            return; // Validazione difensiva: nessun criterio, nessuna azione
        }

        // A) Nome della playlist: lo chiediamo all'utente con un default sensato
        TextInputDialog dialog = new TextInputDialog("Playlist " + tag.name());
        dialog.setTitle("Crea Playlist da Tag");
        dialog.setHeaderText(null);
        dialog.setContentText("Nome della nuova playlist:");
        styleDialog(dialog);

        Optional<String> result = dialog.showAndWait();
        if (result.isEmpty()) {
            return; // L'utente ha annullato il dialog
        }
        String playlistName = result.get().trim();
        if (playlistName.isEmpty()) {
            return; // Nome vuoto: non si genera nulla
        }

        // B) + C) Strategia di filtraggio per tag e generazione tramite il Model,
        // incapsulata in un comando così da essere annullabile/ripristinabile (US-16).
        TrackFilterStrategy strategy = new TagFilterStrategy(tag);
        try {
            executeTracked(new GeneratePlaylistCommand(model, playlistName, strategy));
            // D) Refresh della sidebar via l'infrastruttura esistente
            updatePlaylistsDisplay();
            mainViewController.showMessage(
                "Playlist '" + playlistName + "' generata con successo!", "Successo");
        } catch (IllegalArgumentException ex) {
            mainViewController.showError(ex.getMessage(), "Errore Generazione Playlist");
        }
    }

    /**
     * Handler condiviso (catalogo e playlist) per il toggle di un {@link VisualTag}
     * su una traccia (US-20). Valida l'input e delega al Model; la mutazione,
     * avvenendo su un'istanza {@link Track} condivisa, si riflette ovunque la
     * traccia sia presente, e la notifica del Model aggiorna entrambe le view.
     *
     * @param track    la traccia su cui agire (ignorata se {@code null})
     * @param tag      il tag da aggiungere o rimuovere
     * @param selected {@code true} per aggiungere il tag, {@code false} per rimuoverlo
     */
    private void handleTagToggle(Track track, VisualTag tag, boolean selected) {
        if (track == null) {
            return; // Validazione: senza traccia non si esegue alcuna mutazione
        }
        if (selected) {
            model.addTagToTrack(track, tag);
        } else {
            model.removeTagFromTrack(track, tag);
        }
    }

    private void showPlaylistView(String playlistName) {
        this.activePlaylistName = playlistName;
        mainViewController.setActivePlaylist(playlistName);
        playlistViewController.setPlaylistName(playlistName);
        List<Track> playlistTracks = model.getTracksFromPlaylist(playlistName);
        playlistViewController.displayPlaylistTracks(playlistTracks);

        playlistViewController.setPlayPlaylistListener(() -> {
            com.musicmanager.model.entities.Playlist playlist = model.getPlaylistByName(playlistName);
            if (playlist != null && !playlist.getTracks().isEmpty()) {
                playlistViewController.setIsPlaybackSource(true);
                catalogViewController.setIsPlaybackSource(false);
                com.musicmanager.model.playback.state.PlaybackContext pbCtx = model.getPlaybackContext();
                pbCtx.loadPlaylist(playlist);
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

        playlistViewController.setReorderTrackListener((fromIndex, toIndex) -> {
            new Thread(() -> {
                try {
                    model.reorderTrackInPlaylist(playlistName, fromIndex, toIndex);
                    Platform.runLater(() -> showPlaylistView(playlistName));
                } catch (IllegalArgumentException ex) {
                    Platform.runLater(() -> mainViewController.showError(ex.getMessage(), "Errore Riordinamento"));
                }
            }).start();
        });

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
        catalogLayout.getStyleClass().add("content-pane");
        HBox topBar = new HBox(10);
        topBar.getStyleClass().add("top-bar-sm");
        
        Button btnConfirmAdd = new Button("✓ Conferma aggiunta alla playlist: " + playlistName);
        btnConfirmAdd.getStyleClass().add("btn-primary");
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
        styleDialog(alert);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    /**
     * Applica il foglio di stile dell'applicazione a un dialog JavaFX,
     * in modo che i popup (Alert, TextInputDialog, ChoiceDialog) adottino
     * la stessa palette Gunmetal/Porcelain della finestra principale.
     *
     * @param dialog il dialog da stilizzare
     */
    private void styleDialog(Dialog<?> dialog) {
        if (stylesheetUrl != null) {
            dialog.getDialogPane().getStylesheets().add(stylesheetUrl);
        }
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
package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.entities.Track;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

/**
 * Controller JavaFX per la visualizzazione di una singola Playlist.
 *
 * <p>Gestisce la visualizzazione dinamica della playlist:
 * - Se vuota: mostra un grande pulsante "+ Aggiungi una traccia alla playlist"
 * - Se popolata: mostra una TableView (sola lettura) con pulsante in alto a destra</p>
 *
 * @version 1.0.0
 * @since Sprint 2 — Gestione Playlist
 */
public class PlaylistViewController {

    private static final Logger logger = LoggerFactory.getLogger(PlaylistViewController.class);

    @FXML
    private Label playlistNameLabel;

    @FXML
    private Button btnAddTracksToPlaylist;

    @FXML
    private VBox centerContainer;

    private final ObservableList<Track> playlistTracks = FXCollections.observableArrayList();
    private AddTracksListener addTracksListener;

    @FXML
    public void initialize() {
        logger.debug("PlaylistViewController inizializzato");
        btnAddTracksToPlaylist.setOnAction(event -> {
            if (addTracksListener != null) {
                addTracksListener.onAddTracks();
            }
        });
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
        playlistTracks.clear();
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
        TableView<Track> playlistTable = createPlaylistTable();
        playlistTable.setItems(FXCollections.observableArrayList(tracks));
        
        // Aggiungiamo la tabella al container
        VBox.setVgrow(playlistTable, javafx.scene.layout.Priority.ALWAYS);
        centerContainer.getChildren().add(playlistTable);

        // Nasconde il pulsante in alto se la playlist è vuota
        btnAddTracksToPlaylist.setVisible(!tracks.isEmpty());
    }

    /**
     * Crea e configura una TableView per la visualizzazione delle tracce della playlist.
     *
     * @return la TableView configurata (sola lettura)
     */
    @SuppressWarnings("unchecked")
    private TableView<Track> createPlaylistTable() {
        TableView<Track> table = new TableView<>();
        table.setStyle("-fx-font-size: 11;");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // Colonna Titolo
        TableColumn<Track, String> titleCol = new TableColumn<>("Titolo");
        titleCol.setCellValueFactory(new PropertyValueFactory<>("title"));
        titleCol.setPrefWidth(250);

        // Colonna Autore
        TableColumn<Track, String> authorCol = new TableColumn<>("Autore");
        authorCol.setCellValueFactory(new PropertyValueFactory<>("author"));
        authorCol.setPrefWidth(200);

        // Colonna Durata
        TableColumn<Track, String> durationCol = new TableColumn<>("Durata");
        durationCol.setCellValueFactory(cellData -> 
            javafx.beans.binding.Bindings.createStringBinding(
                () -> formatDuration(cellData.getValue().getDuration())
            )
        );
        durationCol.setPrefWidth(100);

        // Colonna Genere
        TableColumn<Track, String> genreCol = new TableColumn<>("Genere");
        genreCol.setCellValueFactory(new PropertyValueFactory<>("genre"));
        genreCol.setPrefWidth(100);

        // Colonna Anno
        TableColumn<Track, Integer> yearCol = new TableColumn<>("Anno");
        yearCol.setCellValueFactory(new PropertyValueFactory<>("year"));
        yearCol.setPrefWidth(80);

        table.getColumns().addAll(titleCol, authorCol, durationCol, genreCol, yearCol);
        table.setEditable(false);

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
     * Formatta la durata in secondi nel formato mm:ss.
     *
     * @param seconds la durata in secondi
     * @return la stringa formattata
     */
    private String formatDuration(int seconds) {
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }

    /**
     * Interfaccia per il listener di aggiunta tracce.
     */
    public interface AddTracksListener {
        void onAddTracks();
    }
}

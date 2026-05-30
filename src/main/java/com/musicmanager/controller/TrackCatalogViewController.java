package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.converter.IntegerStringConverter;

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
public class TrackCatalogViewController implements CatalogObserver {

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

        trackTable.setItems(tracks);
        trackTable.setEditable(true);

        logger.debug("TrackCatalogViewController inizializzato");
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
        btnRemove.setOnAction(event -> listener.onRemoveTrack(getSelectedTrack()));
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

    public interface RemoveTrackListener {
        void onRemoveTrack(Track track);
    }
}

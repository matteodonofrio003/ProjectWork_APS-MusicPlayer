package com.musicmanager.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;

public class MainViewController {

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
    private BorderPane catalogContainer;

    private TextField titleField;
    private TextField authorField;
    private TextField durationField;
    private TextField genreField;
    private TextField yearField;
    private Button submitButton;

    private SubmitTrackListener submitListener;
    private String activePlaylistName = null;

    @FXML
    public void initialize() {
        logger.debug("MainViewController correttamente istanziato");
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

    public void setCreatePlaylistListener(Runnable onCreatePlaylist) {
        if (btnCreatePlaylist != null) {
            btnCreatePlaylist.setOnAction(event -> { if (onCreatePlaylist != null) onCreatePlaylist.run(); });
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
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if (item.equals(activePlaylistName)) {
                            setStyle("-fx-background-color: #3d5a99; -fx-text-fill: white; -fx-font-weight: bold;");
                        } else {
                            setStyle("");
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
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public void showError(String message, String title) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public interface SubmitTrackListener { void onSubmit(); }
    public interface PlaylistSelectionListener { void onPlaylistSelected(String playlistName); }
}
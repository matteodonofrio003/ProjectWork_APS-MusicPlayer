package com.musicmanager.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;

import java.util.List;

/**
 * Controller per la HomeView. Gestisce la visualizzazione delle classifiche top-N.
 */
public class HomeViewController {

    @FXML
    private ListView<String> topTracksListView;

    @FXML
    private ListView<String> topPlaylistsListView;

    /**
     * Aggiorna la lista dei brani più riprodotti.
     * @param topTracks Lista formattata dei top brani.
     */
    public void updateTopTracks(List<String> topTracks) {
        if (topTracksListView != null) {
            Platform.runLater(() -> topTracksListView.getItems().setAll(topTracks));
        }
    }

    /**
     * Aggiorna la lista delle playlist più riprodotte.
     * @param topPlaylists Lista formattata delle top playlist.
     */
    public void updateTopPlaylists(List<String> topPlaylists) {
        if (topPlaylistsListView != null) {
            Platform.runLater(() -> topPlaylistsListView.getItems().setAll(topPlaylists));
        }
    }
}

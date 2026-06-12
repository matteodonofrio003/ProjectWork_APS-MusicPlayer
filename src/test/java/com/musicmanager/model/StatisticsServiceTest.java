package com.musicmanager.model;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("StatisticsService — Top N Tracks and Playlists")
public class StatisticsServiceTest {

    private CatalogModelAdapter adapter;
    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        Catalog catalog = new Catalog();
        PlaylistManager playlistManager = new PlaylistManager();
        adapter = new CatalogModelAdapter(catalog, playlistManager);
        statisticsService = adapter.getStatisticsService();

        // Aggiungiamo tracce
        adapter.addTrack("Track A", "Author 1", 100, "Pop", 2020);
        adapter.addTrack("Track B", "Author 2", 120, "Rock", 2021);
        adapter.addTrack("Track C", "Author 3", 140, "Jazz", 2022);
        adapter.addTrack("Track D", "Author 4", 160, "Classic", 2023);

        List<Track> tracks = adapter.getAllTracks();
        
        // Simula riproduzioni:
        // Track A: 5 ascolti
        // Track B: 2 ascolti
        // Track C: 10 ascolti
        // Track D: 0 ascolti
        for (int i = 0; i < 5; i++) tracks.get(0).incrementPlayCount();
        for (int i = 0; i < 2; i++) tracks.get(1).incrementPlayCount();
        for (int i = 0; i < 10; i++) tracks.get(2).incrementPlayCount();

        // Aggiungiamo playlist
        adapter.createPlaylist("Playlist 1");
        adapter.createPlaylist("Playlist 2");
        adapter.createPlaylist("Playlist 3");

        Playlist p1 = adapter.getPlaylistByName("Playlist 1");
        Playlist p2 = adapter.getPlaylistByName("Playlist 2");
        Playlist p3 = adapter.getPlaylistByName("Playlist 3");

        // Simula riproduzioni playlist:
        // Playlist 1: 3 ascolti
        // Playlist 2: 7 ascolti
        // Playlist 3: 1 ascolto
        for (int i = 0; i < 3; i++) p1.incrementPlayCount();
        for (int i = 0; i < 7; i++) p2.incrementPlayCount();
        p3.incrementPlayCount();
    }

    @Test
    @DisplayName("getTopTracks restituisce le N tracce ordinate per playCount decrescente")
    void testGetTopTracks() {
        List<Track> top2 = statisticsService.getTopTracks(2);
        
        assertEquals(2, top2.size());
        assertEquals("Track C", top2.get(0).getTitle()); // 10 ascolti
        assertEquals("Track A", top2.get(1).getTitle()); // 5 ascolti
    }

    @Test
    @DisplayName("getTopTracks gestisce limit maggiore del numero di tracce disponibili")
    void testGetTopTracks_LimitExceedsSize() {
        List<Track> top10 = statisticsService.getTopTracks(10);
        
        assertEquals(4, top10.size());
        assertEquals("Track C", top10.get(0).getTitle());
        assertEquals("Track A", top10.get(1).getTitle());
        assertEquals("Track B", top10.get(2).getTitle());
        assertEquals("Track D", top10.get(3).getTitle());
    }

    @Test
    @DisplayName("getTopPlaylists restituisce le N playlist ordinate per playCount decrescente")
    void testGetTopPlaylists() {
        List<Playlist> top2 = statisticsService.getTopPlaylists(2);
        
        assertEquals(2, top2.size());
        assertEquals("Playlist 2", top2.get(0).getName()); // 7 ascolti
        assertEquals("Playlist 1", top2.get(1).getName()); // 3 ascolti
    }

    @Test
    @DisplayName("getTopTracks con limit <= 0 solleva eccezione")
    void testGetTopTracks_InvalidLimit() {
        assertThrows(IllegalArgumentException.class, () -> statisticsService.getTopTracks(0));
        assertThrows(IllegalArgumentException.class, () -> statisticsService.getTopTracks(-5));
    }
}

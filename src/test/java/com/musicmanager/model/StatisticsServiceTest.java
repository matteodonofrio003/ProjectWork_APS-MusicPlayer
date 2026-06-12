package com.musicmanager.model;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("StatisticsService — Dynamic Threshold Top N")
public class StatisticsServiceTest {

    private CatalogModelAdapter adapter;
    private StatisticsService statisticsService;

    @BeforeEach
    void setUp() {
        Catalog catalog = new Catalog();
        PlaylistManager playlistManager = new PlaylistManager();
        adapter = new CatalogModelAdapter(catalog, playlistManager);
        statisticsService = adapter.getStatisticsService();
    }

    @Test
    @DisplayName("Anche con popolazione ridotta viene applicata la soglia statistica (escludendo tracce deboli)")
    void testSmallPopulationAppliesThreshold() {
        adapter.addTrack("Track 1", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 2", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 3", "Author", 100, "Pop", 2020);

        List<Track> tracks = adapter.getAllTracks();
        for(int i=0; i<5; i++) tracks.get(0).incrementPlayCount(); // Track 1: 5
        for(int i=0; i<2; i++) tracks.get(1).incrementPlayCount(); // Track 2: 2
        for(int i=0; i<10; i++) tracks.get(2).incrementPlayCount(); // Track 3: 10

        List<Track> topTracks = statisticsService.getTopTracks();
        // mu = 5.66, sigma = 3.3, threshold = 8.96
        // Solo la traccia 3 (10) supera la soglia
        assertEquals(1, topTracks.size());
        assertEquals("Track 3", topTracks.get(0).getTitle());
    }

    @Test
    @DisplayName("Soglia dinamica con 5+ tracce: seleziona solo quelle sopra mu + sigma")
    void testDynamicThresholdTracks() {
        adapter.addTrack("Track 1", "Author", 100, "Pop", 2020); // 10
        adapter.addTrack("Track 2", "Author", 100, "Pop", 2020); // 10
        adapter.addTrack("Track 3", "Author", 100, "Pop", 2020); // 10
        adapter.addTrack("Track 4", "Author", 100, "Pop", 2020); // 10
        adapter.addTrack("Track 5", "Author", 100, "Pop", 2020); // 10
        adapter.addTrack("Track 6", "Author", 100, "Pop", 2020); // 100 (Outlier)

        List<Track> tracks = adapter.getAllTracks();
        for(int i=0; i<10; i++) tracks.get(0).incrementPlayCount();
        for(int i=0; i<10; i++) tracks.get(1).incrementPlayCount();
        for(int i=0; i<10; i++) tracks.get(2).incrementPlayCount();
        for(int i=0; i<10; i++) tracks.get(3).incrementPlayCount();
        for(int i=0; i<10; i++) tracks.get(4).incrementPlayCount();
        for(int i=0; i<100; i++) tracks.get(5).incrementPlayCount();

        // media = 150 / 6 = 25
        // solo Track 6 supera la media + dev std
        List<Track> topTracks = statisticsService.getTopTracks();
        assertEquals(1, topTracks.size());
        assertEquals("Track 6", topTracks.get(0).getTitle());
    }

    @Test
    @DisplayName("Nessuna traccia supera la soglia: fallback top 3")
    void testFallbackTop3Tracks() {
        adapter.addTrack("Track 1", "Author", 100, "Pop", 2020); 
        adapter.addTrack("Track 2", "Author", 100, "Pop", 2020); 
        adapter.addTrack("Track 3", "Author", 100, "Pop", 2020); 
        adapter.addTrack("Track 4", "Author", 100, "Pop", 2020); 
        adapter.addTrack("Track 5", "Author", 100, "Pop", 2020); 

        // Tutte a 10 riproduzioni, quindi stdDev = 0, threshold = 10
        // Nessuna > threshold (perché 10 non è > 10)
        List<Track> tracks = adapter.getAllTracks();
        for(Track t : tracks) {
            for(int i=0; i<10; i++) t.incrementPlayCount();
        }

        List<Track> topTracks = statisticsService.getTopTracks();
        assertEquals(3, topTracks.size()); // Fallback alle top 3
    }

    @Test
    @DisplayName("Soglia dinamica con 5+ playlist")
    void testDynamicThresholdPlaylists() {
        adapter.createPlaylist("P1");
        adapter.createPlaylist("P2");
        adapter.createPlaylist("P3");
        adapter.createPlaylist("P4");
        adapter.createPlaylist("P5");
        adapter.createPlaylist("P6");

        // Simulo riproduzioni
        for(int i=0; i<5; i++) adapter.getPlaylistByName("P1").incrementPlayCount();
        for(int i=0; i<5; i++) adapter.getPlaylistByName("P2").incrementPlayCount();
        for(int i=0; i<5; i++) adapter.getPlaylistByName("P3").incrementPlayCount();
        for(int i=0; i<5; i++) adapter.getPlaylistByName("P4").incrementPlayCount();
        for(int i=0; i<5; i++) adapter.getPlaylistByName("P5").incrementPlayCount();
        for(int i=0; i<50; i++) adapter.getPlaylistByName("P6").incrementPlayCount(); // Outlier

        List<Playlist> topPlaylists = statisticsService.getTopPlaylists();
        assertEquals(1, topPlaylists.size());
        assertEquals("P6", topPlaylists.get(0).getName());
    }
}

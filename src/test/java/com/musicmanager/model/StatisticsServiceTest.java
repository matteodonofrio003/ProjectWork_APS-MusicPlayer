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

    @Test
    @DisplayName("Incremento corretto dei contatori (PlayCount)")
    void testPlayCountIncrement() {
        adapter.addTrack("Track 1", "Author", 100, "Pop", 2020);
        Track track = adapter.getAllTracks().get(0);
        
        assertEquals(0, track.getPlayCount(), "Il contatore iniziale deve essere 0");
        
        track.incrementPlayCount();
        track.incrementPlayCount();
        
        assertEquals(2, track.getPlayCount(), "Il contatore deve riflettere il numero esatto di incrementi");
    }

    @Test
    @DisplayName("Stabilità dell'ordinamento a parità di riproduzioni")
    void testStableSortingWithEqualPlayCounts() {
        adapter.addTrack("Track A", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track B", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track C", "Author", 100, "Pop", 2020);
        
        List<Track> tracks = adapter.getAllTracks();
        // Impostiamo lo stesso numero di riproduzioni (tutti a 0)
        // Ma verifichiamo il fallback
        List<Track> topTracks = statisticsService.getTopTracks();
        
        assertEquals(3, topTracks.size());
        // Poiché lo stream preserva l'ordine di inserimento a parità di valore,
        // l'ordinamento dovrebbe essere A, B, C.
        assertEquals("Track A", topTracks.get(0).getTitle());
        assertEquals("Track B", topTracks.get(1).getTitle());
        assertEquals("Track C", topTracks.get(2).getTitle());
        
        // Se ora tutte le tracce hanno 5 riproduzioni
        for(Track t : tracks) {
            for(int i=0; i<5; i++) {
                t.incrementPlayCount();
            }
        }
        
        topTracks = statisticsService.getTopTracks();
        assertEquals(3, topTracks.size());
        assertEquals("Track A", topTracks.get(0).getTitle());
        assertEquals("Track B", topTracks.get(1).getTitle());
        assertEquals("Track C", topTracks.get(2).getTitle());
    }

    @Test
    @DisplayName("Gestione della lista con 0 riproduzioni complessive (boundary case)")
    void testZeroTotalPlayCounts() {
        adapter.addTrack("Track 1", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 2", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 3", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 4", "Author", 100, "Pop", 2020);
        adapter.addTrack("Track 5", "Author", 100, "Pop", 2020);
        
        // Nessuna traccia ha riproduzioni, quindi threshold = 0.
        // topTracks ( > 0 ) è vuoto.
        // fallback ( > 0 ) è vuoto.
        // Il ritorno finale sono le prime 3 tracce.
        
        List<Track> topTracks = statisticsService.getTopTracks();
        
        assertEquals(3, topTracks.size(), "Deve restituire comunque 3 tracce per non avere la home vuota");
        assertEquals("Track 1", topTracks.get(0).getTitle());
        assertEquals("Track 2", topTracks.get(1).getTitle());
        assertEquals("Track 3", topTracks.get(2).getTitle());
        assertEquals(0, topTracks.get(0).getPlayCount());
        
        // Test identico per le playlist
        adapter.createPlaylist("Playlist 1");
        adapter.createPlaylist("Playlist 2");
        adapter.createPlaylist("Playlist 3");
        adapter.createPlaylist("Playlist 4");
        
        List<Playlist> topPlaylists = statisticsService.getTopPlaylists();
        
        assertEquals(3, topPlaylists.size(), "Deve restituire 3 playlist per non avere la home vuota");
        assertEquals("Playlist 1", topPlaylists.get(0).getName());
        assertEquals(0, topPlaylists.get(0).getPlayCount());
    }
}

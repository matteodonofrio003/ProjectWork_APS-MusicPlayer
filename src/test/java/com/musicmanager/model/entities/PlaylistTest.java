package com.musicmanager.model.entities;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"unused", "java:S2201", "java:S1481"})
public class PlaylistTest {

    @Test
    public void testValidPlaylistCreation() {
        // Test di creazione playlist con nome valido
        String playlistName = "My Favorite Songs";
        assertDoesNotThrow(() -> new Playlist(playlistName),
                "La creazione di una playlist con nome valido non dovrebbe lanciare eccezioni");

        Playlist playlist = new Playlist(playlistName);
        assertEquals(playlistName, playlist.getName(),
                "Il nome della playlist dovrebbe essere salvato correttamente");
    }

    @Test
    public void testPlaylistNameWithSpacesTrimmed() {
        // Test che il nome venga trimato
        String nameWithSpaces = "  My Playlist  ";
        Playlist playlist = new Playlist(nameWithSpaces);
        assertEquals("My Playlist", playlist.getName(),
                "Il nome della playlist dovrebbe essere trimato");
    }

    @Test
    public void testNullPlaylistName() {
        // Test che un nome null lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new Playlist(null),
                "Il costruttore dovrebbe lanciare IllegalArgumentException per nome null");
        // exception catturata per verifica
    }

    @Test
    public void testEmptyPlaylistName() {
        // Test che un nome vuoto lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new Playlist(""),
                "Il costruttore dovrebbe lanciare IllegalArgumentException per nome vuoto");
        // exception catturata per verifica
    }

    @Test
    public void testPlaylistNameOnlySpaces() {
        // Test che un nome con solo spazi lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new Playlist("   "),
                "Il costruttore dovrebbe lanciare IllegalArgumentException per nome con solo spazi");
        // exception catturata per verifica
    }

    @Test
    public void testAddTrackToPlaylist() {
        // Test aggiunta traccia alla playlist
        Playlist playlist = new Playlist("Test Playlist");
        
        assertDoesNotThrow(() -> {
            playlist.addTrack("Song Title", "Artist Name", 240, "Rock", 2020);
        }, "L'aggiunta di una traccia non dovrebbe lanciare eccezioni");

        assertEquals(1, playlist.getTracks().size(),
                "La playlist dovrebbe contenere esattamente 1 traccia");
    }

    @Test
    public void testRemoveTrackFromPlaylist() {
        // Test rimozione traccia dalla playlist
        Playlist playlist = new Playlist("Test Playlist");
        playlist.addTrack("Song Title", "Artist Name", 240, "Rock", 2020);
        
        Track track = playlist.getTracks().get(0);
        boolean removed = playlist.removeTrack(track);
        
        assertTrue(removed, "La traccia dovrebbe essere rimossa correttamente");
        assertEquals(0, playlist.getTracks().size(),
                "La playlist dovrebbe essere vuota dopo la rimozione");
    }

    @Test
    public void testGetTracksReturnsIndependentCopy() {
        // Test che getTracks() ritorni una copia indipendente
        Playlist playlist = new Playlist("Test Playlist");
        playlist.addTrack("Song 1", "Artist 1", 240, "Rock", 2020);
        
        List<Track> tracks1 = playlist.getTracks();
        List<Track> tracks2 = playlist.getTracks();
        
        assertNotSame(tracks1, tracks2,
                "getTracks() dovrebbe restituire una nuova lista ogni volta");
        assertEquals(tracks1.size(), tracks2.size(),
                "Le liste dovrebbero avere lo stesso numero di elementi");
    }

    @Test
    public void testEmptyPlaylistGetTracks() {
        // Test che una playlist vuota ritorni una lista vuota
        Playlist playlist = new Playlist("Empty Playlist");
        
        List<Track> tracks = playlist.getTracks();
        
        assertNotNull(tracks, "getTracks() non dovrebbe ritornare null");
        assertEquals(0, tracks.size(), "La lista delle tracce dovrebbe essere vuota");
    }

    // =========================================================================
    // reorderTrack()
    // =========================================================================

    @Test
    public void testReorderTrack_validIndices() {
        Playlist playlist = new Playlist("Test Playlist");
        playlist.addTrack("Song 1", "Artist 1", 240, "Rock", 2020);
        playlist.addTrack("Song 2", "Artist 2", 240, "Rock", 2020);
        playlist.addTrack("Song 3", "Artist 3", 240, "Rock", 2020);

        playlist.reorderTrack(0, 2);

        List<Track> tracks = playlist.getTracks();
        assertEquals("Song 2", tracks.get(0).getTitle());
        assertEquals("Song 3", tracks.get(1).getTitle());
        assertEquals("Song 1", tracks.get(2).getTitle());
    }

    @Test
    public void testReorderTrack_outOfBoundsIndices() {
        Playlist playlist = new Playlist("Test Playlist");
        playlist.addTrack("Song 1", "Artist 1", 240, "Rock", 2020);

        // Se gli indici sono fuori limite, il metodo non dovrebbe lanciare eccezioni ma ignorare l'operazione
        assertDoesNotThrow(() -> playlist.reorderTrack(-1, 0));
        assertDoesNotThrow(() -> playlist.reorderTrack(0, 5));
        
        List<Track> tracks = playlist.getTracks();
        assertEquals(1, tracks.size());
        assertEquals("Song 1", tracks.get(0).getTitle());
    }

    @Test
    public void testReorderTrack_singleTrackPlaylist() {
        Playlist playlist = new Playlist("Test Playlist");
        playlist.addTrack("Song 1", "Artist 1", 240, "Rock", 2020);

        playlist.reorderTrack(0, 0);

        List<Track> tracks = playlist.getTracks();
        assertEquals(1, tracks.size());
        assertEquals("Song 1", tracks.get(0).getTitle());
    }
}

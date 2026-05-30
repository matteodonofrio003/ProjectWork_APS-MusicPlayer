package com.musicmanager.model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.Playlist;

@SuppressWarnings({"unused", "java:S2201", "java:S1481"})
public class PlaylistManagerTest {

    private PlaylistManager playlistManager;

    @BeforeEach
    public void setUp() {
        playlistManager = new PlaylistManager();
    }

    @Test
    public void testCreateValidPlaylist() {
        // Test creazione playlist con nome valido
        String playlistName = "My Music";
        Playlist playlist = playlistManager.createPlaylist(playlistName);

        assertNotNull(playlist, "La playlist creata non dovrebbe essere null");
        assertEquals(playlistName, playlist.getName(),
                "Il nome della playlist dovrebbe corrispondere al nome passato");
        assertEquals(1, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe essere 1");
    }

    @Test
    public void testCreatePlaylistNullName() {
        // Test che la creazione con nome null lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> playlistManager.createPlaylist(null),
                "La creazione di una playlist con nome null dovrebbe lanciare IllegalArgumentException");
        // exception catturata per verifica
        assertEquals(0, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 0");
    }

    @Test
    public void testCreatePlaylistEmptyName() {
        // Test che la creazione con nome vuoto lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> playlistManager.createPlaylist(""),
                "La creazione di una playlist con nome vuoto dovrebbe lanciare IllegalArgumentException");
        // exception catturata per verifica
        assertEquals(0, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 0");
    }

    @Test
    public void testCreatePlaylistOnlySpaces() {
        // Test che la creazione con nome solo spazi lanzi IllegalArgumentException
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> playlistManager.createPlaylist("   "),
                "La creazione di una playlist con nome solo spazi dovrebbe lanciare IllegalArgumentException");
        // exception catturata per verifica
        assertEquals(0, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 0");
    }

    @Test
    public void testCreatePlaylistNameTrimmed() {
        // Test che il nome venga trimato
        String nameWithSpaces = "  Favorite Songs  ";
        Playlist playlist = playlistManager.createPlaylist(nameWithSpaces);

        assertEquals("Favorite Songs", playlist.getName(),
                "Il nome della playlist dovrebbe essere trimato");
    }

    @Test
    public void testCreatePlaylistDuplicateName() {
        // Test che la creazione di una playlist con nome duplicato lanzi IllegalArgumentException
        playlistManager.createPlaylist("Rock Playlist");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, 
                () -> playlistManager.createPlaylist("Rock Playlist"),
                "La creazione di una playlist con nome duplicato dovrebbe lanciare IllegalArgumentException");
        // exception catturata per verifica
        
        assertEquals(1, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 1");
    }

    @Test
    public void testCreatePlaylistDuplicateNameCaseInsensitive() {
        // Test che la ricerca di duplicati sia case-insensitive
        playlistManager.createPlaylist("Rock Playlist");

        IllegalArgumentException exception1 = assertThrows(IllegalArgumentException.class,
                () -> playlistManager.createPlaylist("rock playlist"),
                "La creazione dovrebbe riconoscere il duplicato case-insensitive");
        // exception1 catturata per verifica

        IllegalArgumentException exception2 = assertThrows(IllegalArgumentException.class,
                () -> playlistManager.createPlaylist("ROCK PLAYLIST"),
                "La creazione dovrebbe riconoscere il duplicato case-insensitive");
        // exception2 catturata per verifica

        assertEquals(1, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 1");
    }

    @Test
    public void testCreateMultiplePlaylists() {
        // Test creazione di più playlist con nomi diversi
        Playlist playlist1 = playlistManager.createPlaylist("Rock");
        Playlist playlist2 = playlistManager.createPlaylist("Jazz");
        Playlist playlist3 = playlistManager.createPlaylist("Pop");

        assertEquals(3, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe essere 3");
        assertNotNull(playlist1);
        assertNotNull(playlist2);
        assertNotNull(playlist3);
    }

    @Test
    public void testRemovePlaylist() {
        // Test rimozione playlist
        Playlist playlist = playlistManager.createPlaylist("To Remove");
        assertEquals(1, playlistManager.getPlaylistCount());

        boolean removed = playlistManager.removePlaylist(playlist);

        assertTrue(removed, "La playlist dovrebbe essere rimossa correttamente");
        assertEquals(0, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe essere 0 dopo la rimozione");
    }

    @Test
    public void testRemovePlaylistNull() {
        // Test che la rimozione di null lanzi NullPointerException
        NullPointerException exception = assertThrows(NullPointerException.class, () -> playlistManager.removePlaylist(null),
                "La rimozione di null dovrebbe lanciare NullPointerException");
        // exception catturata per verifica
    }

    @Test
    public void testRemoveNonExistentPlaylist() {
        // Test rimozione di una playlist non presente
        playlistManager.createPlaylist("Existing");
        Playlist nonExistent = new Playlist("Non Existent");

        boolean removed = playlistManager.removePlaylist(nonExistent);

        assertFalse(removed, "La rimozione di una playlist non esistente dovrebbe ritornare false");
        assertEquals(1, playlistManager.getPlaylistCount(),
                "Il numero di playlist dovrebbe rimanere 1");
    }

    @Test
    public void testFindPlaylistByName() {
        // Test ricerca playlist per nome
        playlistManager.createPlaylist("My Playlist");

        Playlist found = playlistManager.findPlaylistByName("My Playlist");

        assertNotNull(found, "La playlist dovrebbe essere trovata");
        assertEquals("My Playlist", found.getName());
    }

    @Test
    public void testFindPlaylistByNameCaseInsensitive() {
        // Test che la ricerca sia case-insensitive
        playlistManager.createPlaylist("Rock Playlist");

        Playlist found1 = playlistManager.findPlaylistByName("rock playlist");
        Playlist found2 = playlistManager.findPlaylistByName("ROCK PLAYLIST");
        Playlist found3 = playlistManager.findPlaylistByName("Rock Playlist");

        assertNotNull(found1, "La playlist dovrebbe essere trovata con case diverso");
        assertNotNull(found2, "La playlist dovrebbe essere trovata con case diverso");
        assertNotNull(found3, "La playlist dovrebbe essere trovata con case corretto");
        assertEquals(found1, found2, "Tutte le ricerche dovrebbero restituire la stessa playlist");
    }

    @Test
    public void testFindPlaylistByNameNotFound() {
        // Test ricerca di playlist non esistente
        playlistManager.createPlaylist("Existing");

        Playlist found = playlistManager.findPlaylistByName("Non Existent");

        assertNull(found, "La ricerca di una playlist non esistente dovrebbe ritornare null");
    }

    @Test
    public void testFindPlaylistByNameNull() {
        // Test ricerca con nome null
        playlistManager.createPlaylist("Existing");

        Playlist found = playlistManager.findPlaylistByName(null);

        assertNull(found, "La ricerca con nome null dovrebbe ritornare null");
    }

    @Test
    public void testFindPlaylistByNameEmpty() {
        // Test ricerca con nome vuoto
        playlistManager.createPlaylist("Existing");

        Playlist found = playlistManager.findPlaylistByName("");

        assertNull(found, "La ricerca con nome vuoto dovrebbe ritornare null");
    }

    @Test
    public void testGetAllPlaylists() {
        // Test recupero di tutte le playlist
        playlistManager.createPlaylist("Playlist 1");
        playlistManager.createPlaylist("Playlist 2");

        List<Playlist> allPlaylists = playlistManager.getAllPlaylists();

        assertNotNull(allPlaylists, "La lista di playlist non dovrebbe essere null");
        assertEquals(2, allPlaylists.size(), "La lista dovrebbe contenere 2 playlist");
    }

    @Test
    public void testGetAllPlaylistsReturnsUnmodifiable() {
        // Test che getAllPlaylists() ritorni una lista non modificabile
        playlistManager.createPlaylist("Original");

        List<Playlist> allPlaylists = playlistManager.getAllPlaylists();

        UnsupportedOperationException exception = assertThrows(UnsupportedOperationException.class, () -> allPlaylists.add(new Playlist("New")),
                "La lista restituita dovrebbe essere non modificabile");
        // exception catturata per verifica
    }

    @Test
    public void testGetPlaylistCount() {
        // Test numero di playlist
        assertEquals(0, playlistManager.getPlaylistCount(), "Inizialmente non dovrebbero esserci playlist");

        playlistManager.createPlaylist("First");
        assertEquals(1, playlistManager.getPlaylistCount(), "Dovrebbe esserci 1 playlist");

        playlistManager.createPlaylist("Second");
        assertEquals(2, playlistManager.getPlaylistCount(), "Dovrebbe esserci 2 playlist");

        Playlist playlist = playlistManager.findPlaylistByName("First");
        playlistManager.removePlaylist(playlist);
        assertEquals(1, playlistManager.getPlaylistCount(), "Dovrebbe esserci 1 playlist dopo la rimozione");
    }

    @Test
    public void testEmptyPlaylistManager() {
        // Test PlaylistManager vuoto
        assertEquals(0, playlistManager.getPlaylistCount(), "Inizialmente dovrebbe essere vuoto");

        List<Playlist> allPlaylists = playlistManager.getAllPlaylists();
        assertTrue(allPlaylists.isEmpty(), "La lista di playlist dovrebbe essere vuota");
        
        Playlist found = playlistManager.findPlaylistByName("Anything");
        assertNull(found, "La ricerca in un manager vuoto dovrebbe ritornare null");
    }
}

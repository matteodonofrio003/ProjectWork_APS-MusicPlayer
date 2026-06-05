package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;

/**
 * Test suite per {@link DeletePlaylistCommand}.
 */
@DisplayName("DeletePlaylistCommand Test Suite")
public class DeletePlaylistCommandTest {

    private static final String PLAYLIST_NAME = "Rock Classics";

    private CatalogModelAdapter adapter;

    @BeforeEach
    public void setUp() {
        Catalog catalog = new Catalog();
        PlaylistManager playlistManager = new PlaylistManager();
        adapter = new CatalogModelAdapter(catalog, playlistManager);
    }

    private void assertPlaylistExists(String name) {
        assertNotNull(adapter.getPlaylistByName(name),
                "La playlist \"" + name + "\" dovrebbe esistere");
    }

    private void assertPlaylistDoesNotExist(String name) {
        assertNull(adapter.getPlaylistByName(name),
                "La playlist \"" + name + "\" non dovrebbe esistere");
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class,
                () -> new DeletePlaylistCommand(null, PLAYLIST_NAME));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se playlistName è null")
    public void constructor_nullPlaylistName_shouldThrow() {
        assertThrows(NullPointerException.class,
                () -> new DeletePlaylistCommand(adapter, null));
    }

    // =========================================================================
    // execute()
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe eliminare la playlist dalla collezione")
    public void execute_validPlaylist_shouldDelete() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();

        assertPlaylistDoesNotExist(PLAYLIST_NAME);
    }

    @Test
    @DisplayName("execute() dovrebbe lanciare IllegalArgumentException se la playlist non esiste")
    public void execute_unknownPlaylist_shouldThrow() {
        Command command = new DeletePlaylistCommand(adapter, "Inesistente");

        assertThrows(IllegalArgumentException.class, command::execute);
    }

    @Test
    @DisplayName("execute() chiamato due volte consecutivamente dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    // =========================================================================
    // undo()
    // =========================================================================

    @Test
    @DisplayName("undo() dovrebbe ripristinare una playlist vuota eliminata")
    public void undo_emptyPlaylist_shouldRestore() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        command.undo();

        assertPlaylistExists(PLAYLIST_NAME);
        assertEquals(0, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size(),
                "La playlist ripristinata dovrebbe essere vuota");
    }

    @Test
    @DisplayName("undo() dovrebbe ripristinare una playlist con il suo contenuto originale")
    public void undo_playlistWithTracks_shouldRestoreContent() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        Track track = adapter.getAllTracks().get(0);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, java.util.List.of(track));

        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();
        command.undo();

        assertPlaylistExists(PLAYLIST_NAME);
        assertEquals(1, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size(),
                "La playlist ripristinata dovrebbe contenere la traccia originale");
        assertEquals("Bohemian Rhapsody",
                adapter.getTracksFromPlaylist(PLAYLIST_NAME).get(0).getTitle());
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);

        assertThrows(IllegalStateException.class, command::undo);
    }

    @Test
    @DisplayName("execute() → undo() → execute() dovrebbe essere supportato (preparazione per Redo)")
    public void execute_undo_execute_shouldBeRepeatable() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new DeletePlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();
        command.undo();
        command.execute();

        assertPlaylistDoesNotExist(PLAYLIST_NAME);
    }
}

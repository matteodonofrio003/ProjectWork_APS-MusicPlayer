package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;

/**
 * Test suite per {@link AddTrackCommand} (US-16).
 */
@DisplayName("AddTrackCommand Test Suite")
public class AddTrackCommandTest {

    private static final String PLAYLIST_NAME = "My Playlist";

    private CatalogModelAdapter adapter;
    private Track track;

    @BeforeEach
    public void setUp() {
        adapter = new CatalogModelAdapter(new Catalog(), new PlaylistManager());
        track = adapter.createTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
    }

    private boolean catalogContains(Track t) {
        return adapter.getAllTracks().contains(t);
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new AddTrackCommand(null, track, null));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se track è null")
    public void constructor_nullTrack_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new AddTrackCommand(adapter, null, null));
    }

    // =========================================================================
    // Libreria (catalogo)
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe aggiungere la traccia alla libreria")
    public void execute_catalog_shouldAddTrack() {
        Command command = new AddTrackCommand(adapter, track, null);

        command.execute();

        assertTrue(catalogContains(track), "la traccia dovrebbe essere nel catalogo");
    }

    @Test
    @DisplayName("undo() dovrebbe rimuovere dalla libreria la traccia aggiunta")
    public void undo_catalog_shouldRemoveTrack() {
        Command command = new AddTrackCommand(adapter, track, null);
        command.execute();

        command.undo();

        assertEquals(0, adapter.getAllTracks().size(), "il catalogo dovrebbe tornare vuoto");
    }

    // =========================================================================
    // Playlist
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe aggiungere la traccia alla playlist indicata")
    public void execute_playlist_shouldAddTrack() {
        adapter.addTrackToCatalog(track);
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new AddTrackCommand(adapter, track, PLAYLIST_NAME);

        command.execute();

        assertEquals(1, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size());
    }

    @Test
    @DisplayName("undo() dovrebbe rimuovere dalla playlist la traccia aggiunta")
    public void undo_playlist_shouldRemoveTrack() {
        adapter.addTrackToCatalog(track);
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new AddTrackCommand(adapter, track, PLAYLIST_NAME);
        command.execute();

        command.undo();

        assertEquals(0, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size());
    }

    // =========================================================================
    // Stato del comando
    // =========================================================================

    @Test
    @DisplayName("execute() chiamato due volte dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        Command command = new AddTrackCommand(adapter, track, null);
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new AddTrackCommand(adapter, track, null);

        assertThrows(IllegalStateException.class, command::undo);
    }

    @Test
    @DisplayName("execute() → undo() → execute() dovrebbe essere ripetibile (Redo)")
    public void execute_undo_execute_shouldBeRepeatable() {
        Command command = new AddTrackCommand(adapter, track, null);

        command.execute();
        command.undo();
        command.execute();

        assertTrue(catalogContains(track));
    }

    // =========================================================================
    // Boundary case: playlist inesistente / rimossa
    // =========================================================================

    @Test
    @DisplayName("undo() su una playlist rimossa nel frattempo non dovrebbe lanciare eccezioni")
    public void undo_removedPlaylist_shouldNotThrow() {
        adapter.addTrackToCatalog(track);
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new AddTrackCommand(adapter, track, PLAYLIST_NAME);
        command.execute();

        adapter.deletePlaylist(PLAYLIST_NAME);

        assertDoesNotThrow(command::undo);
    }
}

package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;

/**
 * Test suite per {@link AddPlaylistCommand} (US-17).
 */
@DisplayName("AddPlaylistCommand Test Suite")
public class AddPlaylistCommandTest {

    private static final String PLAYLIST_NAME = "Rock Classics";

    private CatalogModelAdapter adapter;

    @BeforeEach
    public void setUp() {
        adapter = new CatalogModelAdapter(new Catalog(), new PlaylistManager());
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new AddPlaylistCommand(null, PLAYLIST_NAME));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se playlistName è null")
    public void constructor_nullName_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new AddPlaylistCommand(adapter, null));
    }

    // =========================================================================
    // execute()
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe creare la playlist nella collezione")
    public void execute_shouldCreatePlaylist() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();

        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }

    @Test
    @DisplayName("execute() su un nome già esistente dovrebbe lanciare IllegalArgumentException")
    public void execute_duplicateName_shouldThrow() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);

        assertThrows(IllegalArgumentException.class, command::execute);
    }

    @Test
    @DisplayName("execute() chiamato due volte dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    // =========================================================================
    // undo()
    // =========================================================================

    @Test
    @DisplayName("undo() dovrebbe eliminare la playlist creata")
    public void undo_shouldRemoveCreatedPlaylist() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        command.undo();

        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);

        assertThrows(IllegalStateException.class, command::undo);
    }

    @Test
    @DisplayName("undo() su una playlist già rimossa nel frattempo non dovrebbe lanciare eccezioni")
    public void undo_alreadyRemoved_shouldNotThrow() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();
        adapter.deletePlaylist(PLAYLIST_NAME);

        assertDoesNotThrow(command::undo);
    }

    @Test
    @DisplayName("execute() → undo() → execute() dovrebbe essere ripetibile (Redo)")
    public void execute_undo_execute_shouldBeRepeatable() {
        Command command = new AddPlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();
        command.undo();
        command.execute();

        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }
}

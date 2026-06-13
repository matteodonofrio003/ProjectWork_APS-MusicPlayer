package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.model.filter_strategies.GenreFilterStrategy;
import com.musicmanager.model.filter_strategies.TagFilterStrategy;
import com.musicmanager.model.filter_strategies.TrackFilterStrategy;

/**
 * Test suite per {@link GeneratePlaylistCommand} (US-16/US-17).
 */
@DisplayName("GeneratePlaylistCommand Test Suite")
public class GeneratePlaylistCommandTest {

    private static final String PLAYLIST_NAME = "La tua playlist Rock";

    private CatalogModelAdapter adapter;

    @BeforeEach
    public void setUp() {
        adapter = new CatalogModelAdapter(new Catalog(), new PlaylistManager());
        adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        adapter.addTrack("Hotel California", "Eagles", 390, "Rock", 1976);
        adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class,
                () -> new GeneratePlaylistCommand(null, PLAYLIST_NAME, new GenreFilterStrategy("Rock")));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se playlistName è null")
    public void constructor_nullName_shouldThrow() {
        assertThrows(NullPointerException.class,
                () -> new GeneratePlaylistCommand(adapter, null, new GenreFilterStrategy("Rock")));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se la strategia è null")
    public void constructor_nullStrategy_shouldThrow() {
        assertThrows(NullPointerException.class,
                () -> new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, null));
    }

    // =========================================================================
    // execute()
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe creare e popolare la playlist con i soli brani filtrati")
    public void execute_shouldCreateAndPopulatePlaylist() {
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));

        command.execute();

        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME));
        assertEquals(2, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size(), "Solo i 2 brani Rock");
    }

    @Test
    @DisplayName("execute() con un filtro senza risultati dovrebbe lanciare IllegalArgumentException e non creare nulla")
    public void execute_noMatch_shouldThrowAndNotCreate() {
        Command command = new GeneratePlaylistCommand(adapter, "Jazz Night", new GenreFilterStrategy("Jazz"));

        assertThrows(IllegalArgumentException.class, command::execute);
        assertNull(adapter.getPlaylistByName("Jazz Night"));
    }

    @Test
    @DisplayName("execute() con nome già esistente dovrebbe lanciare IllegalArgumentException")
    public void execute_duplicateName_shouldThrow() {
        adapter.createPlaylist(PLAYLIST_NAME);
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));

        assertThrows(IllegalArgumentException.class, command::execute);
    }

    @Test
    @DisplayName("execute() chiamato due volte dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    @Test
    @DisplayName("una strategia per tag deve produrre una playlist dinamica anche via Command")
    public void execute_tagStrategy_shouldMarkPlaylistDynamic() {
        Track favorite = adapter.getAllTracks().get(0);
        adapter.addTagToTrack(favorite, VisualTag.FAVORITE);
        Command command = new GeneratePlaylistCommand(adapter, "Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

        command.execute();

        Playlist playlist = adapter.getPlaylistByName("Preferiti");
        assertNotNull(playlist);
        assertTrue(playlist.isDynamic(), "La playlist generata da tag deve restare dinamica");
        assertEquals(VisualTag.FAVORITE, playlist.getTagCriterion());
    }

    // =========================================================================
    // undo()
    // =========================================================================

    @Test
    @DisplayName("undo() dovrebbe eliminare la playlist generata")
    public void undo_shouldRemoveGeneratedPlaylist() {
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));
        command.execute();

        command.undo();

        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));

        assertThrows(IllegalStateException.class, command::undo);
    }

    @Test
    @DisplayName("undo() su una playlist già rimossa nel frattempo non dovrebbe lanciare eccezioni")
    public void undo_alreadyRemoved_shouldNotThrow() {
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, new GenreFilterStrategy("Rock"));
        command.execute();
        adapter.deletePlaylist(PLAYLIST_NAME);

        assertDoesNotThrow(command::undo);
    }

    // =========================================================================
    // Redo (execute → undo → execute)
    // =========================================================================

    @Test
    @DisplayName("execute() → undo() → execute() dovrebbe rigenerare la stessa playlist (Redo)")
    public void execute_undo_execute_shouldBeRepeatable() {
        TrackFilterStrategy strategy = new GenreFilterStrategy("Rock");
        Command command = new GeneratePlaylistCommand(adapter, PLAYLIST_NAME, strategy);

        command.execute();
        command.undo();
        command.execute();

        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME));
        assertEquals(2, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size());
    }
}

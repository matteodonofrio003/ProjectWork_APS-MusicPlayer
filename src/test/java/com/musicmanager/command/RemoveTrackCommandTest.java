package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.PlaylistManager;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;

/**
 * Test suite per {@link RemoveTrackCommand} (US-16).
 */
@DisplayName("RemoveTrackCommand Test Suite")
public class RemoveTrackCommandTest {

    private static final String PLAYLIST_NAME = "My Playlist";

    private CatalogModelAdapter adapter;
    private Track track;

    @BeforeEach
    public void setUp() {
        adapter = new CatalogModelAdapter(new Catalog(), new PlaylistManager());
        adapter.addTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
        track = adapter.getAllTracks().get(0);
    }

    private boolean catalogContains(Track t) {
        return adapter.getAllTracks().contains(t);
    }

    private boolean playlistContains(String name, Track t) {
        return adapter.getTracksFromPlaylist(name).contains(t);
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new RemoveTrackCommand(null, track, null));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se track è null")
    public void constructor_nullTrack_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new RemoveTrackCommand(adapter, null, null));
    }

    // =========================================================================
    // Libreria (catalogo)
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe rimuovere la traccia dalla libreria")
    public void execute_catalog_shouldRemoveTrack() {
        Command command = new RemoveTrackCommand(adapter, track, null);

        command.execute();

        assertFalse(catalogContains(track), "la traccia non dovrebbe più essere nel catalogo");
    }

    @Test
    @DisplayName("undo() dovrebbe reinserire nella libreria la traccia rimossa")
    public void undo_catalog_shouldRestoreTrack() {
        Command command = new RemoveTrackCommand(adapter, track, null);
        command.execute();

        command.undo();

        assertTrue(catalogContains(track), "la traccia dovrebbe essere ripristinata nel catalogo");
        assertEquals(1, adapter.getAllTracks().size());
    }

    @Test
    @DisplayName("undo() di una rimozione dalla libreria dovrebbe ripristinare anche le appartenenze alle playlist (cascade)")
    public void undo_catalog_shouldRestorePlaylistMemberships() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(track));
        Command command = new RemoveTrackCommand(adapter, track, null);

        command.execute();
        assertFalse(catalogContains(track));
        assertFalse(playlistContains(PLAYLIST_NAME, track), "il cascade dovrebbe averla rimossa dalla playlist");

        command.undo();

        assertTrue(catalogContains(track));
        assertTrue(playlistContains(PLAYLIST_NAME, track),
                "l'undo dovrebbe ripristinare anche l'appartenenza alla playlist");
    }

    // =========================================================================
    // Playlist
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe rimuovere la traccia solo dalla playlist indicata")
    public void execute_playlist_shouldRemoveOnlyFromPlaylist() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(track));
        Command command = new RemoveTrackCommand(adapter, track, PLAYLIST_NAME);

        command.execute();

        assertFalse(playlistContains(PLAYLIST_NAME, track));
        assertTrue(catalogContains(track), "la traccia dovrebbe restare nel catalogo");
    }

    @Test
    @DisplayName("undo() dovrebbe reinserire la traccia nella playlist")
    public void undo_playlist_shouldRestoreTrack() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(track));
        Command command = new RemoveTrackCommand(adapter, track, PLAYLIST_NAME);
        command.execute();

        command.undo();

        assertTrue(playlistContains(PLAYLIST_NAME, track));
    }

    // =========================================================================
    // Stato del comando
    // =========================================================================

    @Test
    @DisplayName("execute() chiamato due volte dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        Command command = new RemoveTrackCommand(adapter, track, null);
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new RemoveTrackCommand(adapter, track, null);

        assertThrows(IllegalStateException.class, command::undo);
    }

    // =========================================================================
    // Boundary case: playlist inesistente / rimossa
    // =========================================================================

    @Test
    @DisplayName("undo() su una playlist rimossa nel frattempo non dovrebbe lanciare eccezioni")
    public void undo_removedPlaylist_shouldNotThrow() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(track));
        Command command = new RemoveTrackCommand(adapter, track, PLAYLIST_NAME);
        command.execute();

        adapter.deletePlaylist(PLAYLIST_NAME);

        assertDoesNotThrow(command::undo);
    }

    @Test
    @DisplayName("undo() di una rimozione dalla libreria salta le playlist nel frattempo eliminate")
    public void undo_catalog_withRemovedPlaylist_shouldNotThrow() {
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(track));
        Command command = new RemoveTrackCommand(adapter, track, null);
        command.execute();

        adapter.deletePlaylist(PLAYLIST_NAME);

        assertDoesNotThrow(command::undo);
        assertTrue(catalogContains(track), "la traccia dovrebbe comunque essere ripristinata nel catalogo");
    }
}

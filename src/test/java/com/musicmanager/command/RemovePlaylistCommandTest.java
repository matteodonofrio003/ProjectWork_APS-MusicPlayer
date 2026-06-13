package com.musicmanager.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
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
 * Test suite per {@link RemovePlaylistCommand} (US-17).
 *
 * <p>Verifica l'eliminazione e il ripristino di una playlist con elementi
 * interni, incluso il mantenimento dell'integrità referenziale: le tracce
 * ripristinate restano le stesse istanze presenti nel catalogo.</p>
 */
@DisplayName("RemovePlaylistCommand Test Suite")
public class RemovePlaylistCommandTest {

    private static final String PLAYLIST_NAME = "Rock Classics";

    private CatalogModelAdapter adapter;
    private Track first;
    private Track second;

    @BeforeEach
    public void setUp() {
        adapter = new CatalogModelAdapter(new Catalog(), new PlaylistManager());
        adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        adapter.addTrack("Hotel California", "Eagles", 390, "Rock", 1976);
        first = adapter.getAllTracks().get(0);
        second = adapter.getAllTracks().get(1);
        adapter.createPlaylist(PLAYLIST_NAME);
        adapter.addTracksToPlaylist(PLAYLIST_NAME, List.of(first, second));
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se adapter è null")
    public void constructor_nullAdapter_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new RemovePlaylistCommand(null, PLAYLIST_NAME));
    }

    @Test
    @DisplayName("il costruttore dovrebbe lanciare NullPointerException se playlistName è null")
    public void constructor_nullName_shouldThrow() {
        assertThrows(NullPointerException.class, () -> new RemovePlaylistCommand(adapter, null));
    }

    // =========================================================================
    // execute()
    // =========================================================================

    @Test
    @DisplayName("execute() dovrebbe eliminare la playlist dalla collezione")
    public void execute_shouldRemovePlaylist() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();

        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }

    @Test
    @DisplayName("execute() su una playlist inesistente dovrebbe lanciare IllegalArgumentException")
    public void execute_unknownPlaylist_shouldThrow() {
        Command command = new RemovePlaylistCommand(adapter, "Inesistente");

        assertThrows(IllegalArgumentException.class, command::execute);
    }

    @Test
    @DisplayName("execute() chiamato due volte dovrebbe lanciare IllegalStateException")
    public void execute_twice_shouldThrow() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        assertThrows(IllegalStateException.class, command::execute);
    }

    @Test
    @DisplayName("execute() non dovrebbe rimuovere le tracce dal catalogo")
    public void execute_shouldNotAffectCatalog() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();

        assertEquals(2, adapter.getAllTracks().size(),
                "l'eliminazione di una playlist non deve toccare il catalogo");
    }

    // =========================================================================
    // undo() con elementi interni
    // =========================================================================

    @Test
    @DisplayName("undo() dovrebbe ripristinare la playlist con tutte le sue tracce interne")
    public void undo_shouldRestorePlaylistWithTracks() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();

        command.undo();

        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME));
        List<Track> restored = adapter.getTracksFromPlaylist(PLAYLIST_NAME);
        assertEquals(2, restored.size(), "la playlist ripristinata dovrebbe contenere entrambe le tracce");
        assertEquals("Bohemian Rhapsody", restored.get(0).getTitle());
        assertEquals("Hotel California", restored.get(1).getTitle());
    }

    @Test
    @DisplayName("undo() dovrebbe preservare l'integrità referenziale: le tracce ripristinate sono quelle del catalogo")
    public void undo_shouldPreserveReferentialIntegrity() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);
        command.execute();
        command.undo();

        List<Track> restored = adapter.getTracksFromPlaylist(PLAYLIST_NAME);
        // Ogni traccia ripristinata deve essere ancora presente nel catalogo...
        for (Track t : restored) {
            assertTrue(adapter.getAllTracks().contains(t),
                    "la traccia ripristinata deve esistere nella collezione (catalogo)");
        }
        // ...e deve essere la stessa istanza, non una copia orfana.
        assertSame(first, restored.get(0), "dovrebbe essere reinserita l'istanza originale del catalogo");
        assertSame(second, restored.get(1), "dovrebbe essere reinserita l'istanza originale del catalogo");
    }

    @Test
    @DisplayName("undo() prima di execute() dovrebbe lanciare IllegalStateException")
    public void undo_withoutExecute_shouldThrow() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);

        assertThrows(IllegalStateException.class, command::undo);
    }

    // =========================================================================
    // Ciclo Undo/Redo completo tramite CommandManager
    // =========================================================================

    @Test
    @DisplayName("Undo/Redo via CommandManager dovrebbe eliminare, ripristinare con tracce e rieliminare")
    public void undoRedo_viaManager_shouldRestoreWithTracks() {
        CommandManager manager = new CommandManager();
        manager.executeCommand(new RemovePlaylistCommand(adapter, PLAYLIST_NAME));
        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME), "execute: la playlist dovrebbe essere eliminata");

        assertTrue(manager.undo());
        assertNotNull(adapter.getPlaylistByName(PLAYLIST_NAME), "undo: la playlist dovrebbe tornare");
        assertEquals(2, adapter.getTracksFromPlaylist(PLAYLIST_NAME).size(),
                "undo: le tracce interne dovrebbero essere ripristinate");

        assertTrue(manager.redo());
        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME), "redo: la playlist dovrebbe essere rieliminata");
    }

    @Test
    @DisplayName("execute() → undo() → execute() dovrebbe essere ripetibile (Redo)")
    public void execute_undo_execute_shouldBeRepeatable() {
        Command command = new RemovePlaylistCommand(adapter, PLAYLIST_NAME);

        command.execute();
        command.undo();
        command.execute();

        assertNull(adapter.getPlaylistByName(PLAYLIST_NAME));
    }
}

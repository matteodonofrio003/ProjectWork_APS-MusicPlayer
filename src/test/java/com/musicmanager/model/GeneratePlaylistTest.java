package com.musicmanager.model;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.filter_strategies.GenreFilterStrategy;
import com.musicmanager.model.filter_strategies.TrackFilterStrategy;
import com.musicmanager.model.filter_strategies.YearFilterStrategy;

/**
 * Test suite per {@link CatalogModelAdapter#generatePlaylist(String, TrackFilterStrategy)}.
 *
 * <p>Verifica la generazione automatica di playlist con filtri che non
 * producono risultati, la gestione di boundary case e l'isolamento
 * della playlist generata dalla libreria originale.</p>
 */
@DisplayName("generatePlaylist() Test Suite")
public class GeneratePlaylistTest {

    private Catalog catalog;
    private PlaylistManager playlistManager;
    private CatalogModelAdapter adapter;

    @BeforeEach
    public void setUp() {
        catalog = new Catalog();
        playlistManager = new PlaylistManager();
        adapter = new CatalogModelAdapter(catalog, playlistManager);

        // Catalogo di riferimento con generi variati
        adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        adapter.addTrack("Hotel California", "Eagles", 390, "Rock", 1976);
        adapter.addTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
        adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
        adapter.addTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991);
    }

    // Filtro senza risultati (playlist vuota)
    @Nested
    @DisplayName("Filtro senza risultati")
    public class NoResultFilterTests {

        @Test
        @DisplayName("dovrebbe lanciare eccezione se il filtro per genere non produce risultati")
        public void generatePlaylist_genreNoMatch_shouldThrow() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Jazz");

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("La tua playlist Jazz", strategy));

            assertTrue(ex.getMessage().contains("Nessun brano"),
                    "Il messaggio deve indicare che nessun brano corrisponde");
        }

        @Test
        @DisplayName("dovrebbe lanciare eccezione se il filtro per anno non produce risultati")
        public void generatePlaylist_yearNoMatch_shouldThrow() {
            YearFilterStrategy strategy = new YearFilterStrategy(2000);

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("Il meglio del 2000", strategy));

            assertTrue(ex.getMessage().contains("Nessun brano"),
                    "Il messaggio deve indicare che nessun brano corrisponde");
        }

        @Test
        @DisplayName("il catalogo non deve essere modificato se la generazione fallisce")
        public void generatePlaylist_failure_shouldNotAlterCatalog() {
            int trackCountBefore = adapter.getAllTracks().size();
            GenreFilterStrategy strategy = new GenreFilterStrategy("Jazz");

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("La tua playlist Jazz", strategy));

            assertEquals(trackCountBefore, adapter.getAllTracks().size(),
                    "Il catalogo non deve essere alterato in caso di errore");
        }

        @Test
        @DisplayName("nessuna playlist deve essere creata se il filtro non produce risultati")
        public void generatePlaylist_failure_shouldNotCreatePlaylist() {
            int playlistCountBefore = playlistManager.getPlaylistCount();
            GenreFilterStrategy strategy = new GenreFilterStrategy("Jazz");

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("La tua playlist Jazz", strategy));

            assertEquals(playlistCountBefore, playlistManager.getPlaylistCount(),
                    "Nessuna playlist deve essere aggiunta al manager");
        }
    }

    // Boundary case: metadati null e strategia null
    @Nested
    @DisplayName("Boundary case")
    public class BoundaryCaseTests {

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se la strategia è null")
        public void generatePlaylist_nullStrategy_shouldThrow() {
            assertThrows(NullPointerException.class,
                    () -> adapter.generatePlaylist("Playlist Test", null));
        }

        @Test
        @DisplayName("dovrebbe lanciare eccezione se il nome della playlist è null")
        public void generatePlaylist_nullName_shouldThrow() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist(null, strategy));
        }

        @Test
        @DisplayName("dovrebbe lanciare eccezione se il nome della playlist è vuoto")
        public void generatePlaylist_emptyName_shouldThrow() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("   ", strategy));
        }

        @Test
        @DisplayName("dovrebbe lanciare eccezione se esiste già una playlist con lo stesso nome")
        public void generatePlaylist_duplicateName_shouldThrow() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            // Prima generazione: successo
            adapter.generatePlaylist("La tua playlist Rock", strategy);

            // Seconda generazione con lo stesso nome: deve fallire
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("La tua playlist Rock", strategy));
        }

        @Test
        @DisplayName("il catalogo deve restare intatto dopo un errore per nome duplicato")
        public void generatePlaylist_duplicateName_shouldNotAlterCatalog() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");
            adapter.generatePlaylist("La tua playlist Rock", strategy);

            int trackCountBefore = adapter.getAllTracks().size();

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("La tua playlist Rock", strategy));

            assertEquals(trackCountBefore, adapter.getAllTracks().size());
        }
    }

    // Isolamento della playlist generata dalla libreria
    @Nested
    @DisplayName("Isolamento playlist dalla libreria")
    public class PlaylistIsolationTests {

        @Test
        @DisplayName("la playlist generata deve contenere solo i brani filtrati, non tutto il catalogo")
        public void generatePlaylist_shouldContainOnlyFilteredTracks() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Pop");

            Playlist playlist = adapter.generatePlaylist("La tua playlist Pop", strategy);

            List<Track> playlistTracks = playlist.getTracks();
            assertEquals(1, playlistTracks.size(),
                    "Solo 'Billie Jean' è Pop");
            assertEquals("Billie Jean", playlistTracks.get(0).getTitle());
        }

        @Test
        @DisplayName("la playlist generata con 'Rock' deve includere anche i sotto-generi")
        public void generatePlaylist_rockGenre_shouldIncludeSubGenres() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            Playlist playlist = adapter.generatePlaylist("La tua playlist Rock", strategy);

            List<Track> playlistTracks = playlist.getTracks();
            // Rock (2) + Soft Rock (1) = 3
            assertEquals(3, playlistTracks.size(),
                    "Deve includere Rock e Soft Rock");
        }

        @Test
        @DisplayName("le tracce nella playlist devono essere le stesse istanze del catalogo (condivisione)")
        public void generatePlaylist_shouldShareTrackInstances() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Pop");

            Playlist playlist = adapter.generatePlaylist("La tua playlist Pop", strategy);

            Track fromPlaylist = playlist.getTracks().get(0);
            Track fromCatalog = adapter.getAllTracks().stream()
                    .filter(t -> t.getTitle().equals("Billie Jean"))
                    .findFirst()
                    .orElse(null);

            assertNotNull(fromCatalog);
            assertTrue(fromPlaylist == fromCatalog,
                    "La traccia nella playlist deve essere la stessa istanza del catalogo");
        }

        @Test
        @DisplayName("rimuovere una traccia dalla playlist non deve alterare il catalogo")
        public void generatePlaylist_removeFromPlaylist_shouldNotAffectCatalog() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            Playlist playlist = adapter.generatePlaylist("La tua playlist Rock", strategy);
            int catalogSizeBefore = adapter.getAllTracks().size();

            // Rimuoviamo una traccia dalla playlist generata
            Track toRemove = playlist.getTracks().get(0);
            playlist.removeTrack(toRemove);

            assertEquals(catalogSizeBefore, adapter.getAllTracks().size(),
                    "La rimozione dalla playlist non deve toccare il catalogo");
        }

        @Test
        @DisplayName("la playlist generata per anno deve contenere solo le tracce dell'anno specificato")
        public void generatePlaylist_byYear_shouldContainOnlyMatchingTracks() {
            YearFilterStrategy strategy = new YearFilterStrategy(1975);

            Playlist playlist = adapter.generatePlaylist("Il meglio del 1975", strategy);

            List<Track> playlistTracks = playlist.getTracks();
            assertEquals(1, playlistTracks.size());
            assertEquals("Bohemian Rhapsody", playlistTracks.get(0).getTitle());
            assertEquals(1975, playlistTracks.get(0).getYear());
        }

        @Test
        @DisplayName("aggiungere una traccia al catalogo dopo la generazione non deve alterare la playlist")
        public void generatePlaylist_addToCatalogAfter_shouldNotAffectPlaylist() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Pop");

            Playlist playlist = adapter.generatePlaylist("La tua playlist Pop", strategy);
            int playlistSizeBefore = playlist.getTracks().size();

            // Aggiungiamo un'altra traccia Pop al catalogo
            adapter.addTrack("Thriller", "Michael Jackson", 357, "Pop", 1982);

            assertEquals(playlistSizeBefore, playlist.getTracks().size(),
                    "La playlist generata non deve essere retroattivamente modificata");
        }
    }
}

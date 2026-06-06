package com.musicmanager.model;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.model.entities.Track;

/**
 * Test suite per {@link CatalogModelAdapter}.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CatalogModelAdapter Test Suite")
public class CatalogModelAdapterTest {

    private Catalog catalog;
    private PlaylistManager playlistManager;
    private CatalogModelAdapter adapter;

    @BeforeEach
    public void setUp() {
        catalog = new Catalog();
        playlistManager = new PlaylistManager();
        adapter = new CatalogModelAdapter(catalog, playlistManager);
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Nested
    @DisplayName("Constructor")
    public class ConstructorTests {

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se il Catalog è null")
        public void constructor_shouldThrowIfCatalogIsNull() {
            Exception ex = assertThrows(NullPointerException.class, () -> new CatalogModelAdapter(null, playlistManager));
            assertNotNull(ex);
        }

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se il PlaylistManager è null")
        public void constructor_shouldThrowIfPlaylistManagerIsNull() {
            Exception ex = assertThrows(NullPointerException.class, () -> new CatalogModelAdapter(catalog, null));
            assertNotNull(ex);
        }
    }

    // =========================================================================
    // getAllTracks()
    // =========================================================================

    @Nested
    @DisplayName("getAllTracks()")
    public class GetAllTracksTests {

        @Test
        @DisplayName("dovrebbe restituire una lista vuota per un catalogo nuovo")
        public void getAllTracks_emptyCatalog_returnsEmptyList() {
            assertTrue(adapter.getAllTracks().isEmpty());
        }

        @Test
        @DisplayName("dovrebbe esporre le tracce del Catalog come Track con i getter di dominio corretti")
        public void getAllTracks_exposesDomainTrackGetters() {
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);

            List<Track> tracks = adapter.getAllTracks();

            assertEquals(1, tracks.size());
            Track track = tracks.get(0);
            assertEquals("Bohemian Rhapsody", track.getTitle());
            assertEquals("Queen", track.getAuthor());
            assertEquals(354, track.getDuration());
            assertEquals("Rock", track.getGenre());
            assertEquals(1975, track.getYear());
        }

        @Test
        @DisplayName("dovrebbe riflettere tutte le tracce presenti nel catalogo")
        public void getAllTracks_returnsAllTracks() {
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            catalog.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            assertEquals(2, adapter.getAllTracks().size());
        }

        @Test
        @DisplayName("dovrebbe restituire una lista non modificabile")
        public void getAllTracks_returnsUnmodifiableList() {
            List<Track> tracks = adapter.getAllTracks();
            Exception ex = assertThrows(UnsupportedOperationException.class, () -> tracks.add(null));
            assertNotNull(ex);
        }
    }

    // =========================================================================
    // addTrack() — delega + notifica
    // =========================================================================

    @Nested
    @DisplayName("addTrack()")
    public class AddTrackTests {

        @Test
        @DisplayName("dovrebbe delegare al Catalog rendendo la traccia visibile in getAllTracks()")
        public void addTrack_delegatesToCatalog() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            assertEquals(1, adapter.getAllTracks().size());
            assertEquals("Billie Jean", adapter.getAllTracks().get(0).getTitle());
        }

        @Test
        @DisplayName("dovrebbe notificare gli observer registrati una volta per aggiunta")
        public void addTrack_notifiesRegisteredObservers() {
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("la notifica dovrebbe contenere lo stato aggiornato del catalogo")
        public void addTrack_notificationCarriesUpdatedState() {
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<Track>> captor = ArgumentCaptor.forClass(List.class);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            verify(observer).onCatalogUpdated(captor.capture());
            List<Track> notified = captor.getValue();
            assertEquals(1, notified.size());
            assertEquals("Billie Jean", notified.get(0).getTitle());
        }

        @Test
        @DisplayName("in caso di traccia duplicata non dovrebbe modificare lo stato né notificare")
        public void addTrack_duplicate_doesNotMutateNorNotify() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            Exception ex = assertThrows(IllegalArgumentException.class,
                    () -> adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982));
            assertNotNull(ex);
            assertEquals(1, adapter.getAllTracks().size());
            verify(observer, never()).onCatalogUpdated(anyList());
        }
    }

    // =========================================================================
    // removeTrack() — delega + notifica thread-safe
    // =========================================================================

    @Nested
    @DisplayName("removeTrack()")
    public class RemoveTrackTests {

        @Test
        @DisplayName("dovrebbe delegare al Catalog rimuovendo la traccia da getAllTracks()")
        public void removeTrack_delegatesToCatalog() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            Track track = adapter.getAllTracks().get(0);

            adapter.removeTrack(track);

            assertTrue(adapter.getAllTracks().isEmpty());
        }

        @Test
        @DisplayName("dovrebbe notificare gli observer una sola volta con lo stato aggiornato")
        public void removeTrack_notifiesObserversWithUpdatedState() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            Track toRemove = adapter.getAllTracks().get(0);

            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<Track>> captor = ArgumentCaptor.forClass(List.class);

            adapter.removeTrack(toRemove);

            verify(observer, times(1)).onCatalogUpdated(captor.capture());
            List<Track> notified = captor.getValue();
            assertEquals(1, notified.size());
            assertEquals("Bohemian Rhapsody", notified.get(0).getTitle());
        }

        @Test
        @DisplayName("non dovrebbe mutare lo stato né notificare se la traccia non è nel catalogo")
        public void removeTrack_absentTrack_doesNotMutateNorNotify() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            Track absent = new ProxyTrack("Imagine", "John Lennon", 183, "Rock", 1971, null);
            adapter.removeTrack(absent);

            assertEquals(1, adapter.getAllTracks().size());
            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("removeTrack(null) dovrebbe essere un no-op senza notifica né eccezioni")
        public void removeTrack_null_isNoOp() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            assertDoesNotThrow(() -> adapter.removeTrack(null));
            assertEquals(1, adapter.getAllTracks().size());
            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("US-04 AC2 — dovrebbe rimuovere la traccia da tutte le playlist che la contengono")
        public void removeTrack_cascadesToAllPlaylists() {
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            Track track = adapter.getAllTracks().get(0);

            adapter.createPlaylist("Rock");
            adapter.createPlaylist("Favorites");
            adapter.createPlaylist("Empty");
            adapter.addTracksToPlaylist("Rock", List.of(track));
            adapter.addTracksToPlaylist("Favorites", List.of(track));

            adapter.removeTrack(track);

            assertTrue(adapter.getAllTracks().isEmpty(), "catalogo svuotato");
            assertTrue(adapter.getTracksFromPlaylist("Rock").isEmpty(),
                    "la traccia deve essere rimossa anche dalla playlist Rock");
            assertTrue(adapter.getTracksFromPlaylist("Favorites").isEmpty(),
                    "la traccia deve essere rimossa anche dalla playlist Favorites");
            assertTrue(adapter.getTracksFromPlaylist("Empty").isEmpty(),
                    "la playlist Empty resta vuota");
        }

        @Test
        @DisplayName("US-04 AC2 — non dovrebbe toccare le altre tracce nelle playlist")
        public void removeTrack_cascadeShouldNotAffectOtherTracks() {
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            adapter.addTrack("Imagine", "John Lennon", 183, "Rock", 1971);
            Track toRemove = adapter.getAllTracks().get(0);
            Track toKeep = adapter.getAllTracks().get(1);

            adapter.createPlaylist("Rock");
            adapter.addTracksToPlaylist("Rock", List.of(toRemove, toKeep));

            adapter.removeTrack(toRemove);

            List<Track> playlistTracks = adapter.getTracksFromPlaylist("Rock");
            assertEquals(1, playlistTracks.size(),
                    "la playlist deve conservare le tracce non rimosse");
            assertEquals("Imagine", playlistTracks.get(0).getTitle());
        }

        @Test
        @DisplayName("la notifica dovrebbe essere sicura rispetto alla modifica concorrente degli observer (thread-safe)")
        public void removeTrack_notificationIsSafeAgainstConcurrentObserverModification() {
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            Track toRemove = adapter.getAllTracks().get(0);

            CatalogObserver selfRemoving = new CatalogObserver() {
                @Override
                public void onCatalogUpdated(List<Track> tracks) {
                    adapter.removeObserver(this);
                }
            };
            adapter.addObserver(selfRemoving);

            assertDoesNotThrow(() -> adapter.removeTrack(toRemove));
        }
    }
    // =========================================================================
    // addTracksToPlaylist() — business logic validation
    // =========================================================================

    @Nested
    @DisplayName("addTracksToPlaylist()")
    public class AddTracksToPlaylistTests {

        private String playlistName;

        @BeforeEach
        public void setUpPlaylist() {
            playlistName = "Rock Classics";
            adapter.createPlaylist(playlistName);
            // Inseriamo una traccia nel catalogo generale da usare nei test
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        }

        @Test
        @DisplayName("dovrebbe aggiungere correttamente una traccia valida alla playlist")
        public void addTracks_validTrack_shouldAnimatePlaylist() {
            // Arrange
            Track track = adapter.getAllTracks().get(0);
            List<Track> toAdd = List.of(track);

            // Act
            List<Track> ignored = adapter.addTracksToPlaylist(playlistName, toAdd);

            // Assert
            List<Track> playlistTracks = adapter.getTracksFromPlaylist(playlistName);
            assertEquals(1, playlistTracks.size(), "La playlist dovrebbe contenere 1 traccia");
            assertEquals("Bohemian Rhapsody", playlistTracks.get(0).getTitle());
            assertTrue(ignored.isEmpty(), "Nessuna traccia avrebbe dovuto essere ignorata");
        }

        @Test
        @DisplayName("dovrebbe ignorare e tracciare un elemento null senza crashare")
        public void addTracks_nullTrack_shouldBeIgnoredAndReturned() {
            // Arrange
            List<Track> toAdd = new ArrayList<>();
            toAdd.add(null); // Aggiungiamo un elemento esplicitamente null

            // Act
            List<Track> ignored = adapter.addTracksToPlaylist(playlistName, toAdd);

            // Assert
            List<Track> playlistTracks = adapter.getTracksFromPlaylist(playlistName);
            assertTrue(playlistTracks.isEmpty(), "La playlist dovrebbe essere rimasta vuota");
            assertEquals(1, ignored.size(), "Dovrebbe esserci un elemento nella lista degli ignorati");
            assertNull(ignored.get(0), "L'elemento ignorato deve essere null");
        }

        @Test
        @DisplayName("dovrebbe impedire l'inserimento di tracce duplicate nella stessa playlist")
        public void addTracks_duplicateTrack_shouldIgnoreTheDuplicate() {
            // Arrange
            Track track = adapter.getAllTracks().get(0);
            
            // Forziamo una prima aggiunta per popolare la playlist
            adapter.addTracksToPlaylist(playlistName, List.of(track));

            // Proviamo a riaggiungere la stessa identica traccia (Duplicato)
            List<Track> toAddAgain = List.of(track);

            // Act
            List<Track> ignored = adapter.addTracksToPlaylist(playlistName, toAddAgain);

            // Assert
            List<Track> playlistTracks = adapter.getTracksFromPlaylist(playlistName);
            assertEquals(1, playlistTracks.size(), "La playlist non deve raddoppiare la traccia duplicata");
            assertEquals(1, ignored.size(), "La traccia duplicata deve essere stata respinta e contata");
            assertEquals("Bohemian Rhapsody", ignored.get(0).getTitle(), "La traccia ignorata deve essere quella duplicata");
        }
    }
    
    // =========================================================================
    // removeTrackFromPlaylist() — T7.2
    // =========================================================================

    @Nested
    @DisplayName("removeTrackFromPlaylist()")
    public class RemoveTrackFromPlaylistTests {

        private String playlistName;

        @BeforeEach
        public void setUpPlaylist() {
            playlistName = "My Playlist";
            adapter.createPlaylist(playlistName);
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        }

        @Test
        @DisplayName("dovrebbe rimuovere la traccia e restituire true se presente nella playlist")
        public void removeTrack_present_shouldReturnTrue() {
            Track track = adapter.getAllTracks().get(0);
            adapter.addTracksToPlaylist(playlistName, List.of(track));

            boolean result = adapter.removeTrackFromPlaylist(playlistName, track);

            assertTrue(result, "La rimozione deve restituire true");
            assertTrue(adapter.getTracksFromPlaylist(playlistName).isEmpty(),
                    "La playlist deve essere vuota dopo la rimozione");
        }

        @Test
        @DisplayName("dovrebbe restituire false se la playlist è vuota (traccia non presente)")
        public void removeTrack_emptyPlaylist_shouldReturnFalse() {
            Track track = adapter.getAllTracks().get(0);

            boolean result = adapter.removeTrackFromPlaylist(playlistName, track);

            assertFalse(result, "La playlist è vuota: deve restituire false senza eccezioni");
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se playlistName è null")
        @SuppressWarnings("java:S2201")
        public void removeTrack_nullPlaylistName_shouldThrow() {
            Track track = adapter.getAllTracks().get(0);

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.removeTrackFromPlaylist(null, track));
        }

        @Test
        @DisplayName("dovrebbe restituire false se la traccia non è nella playlist")
        public void removeTrack_absent_shouldReturnFalse() {
            Track inPlaylist = adapter.getAllTracks().get(0);
            adapter.addTracksToPlaylist(playlistName, List.of(inPlaylist));

            catalog.addTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
            Track notInPlaylist = adapter.getAllTracks().get(1);

            boolean result = adapter.removeTrackFromPlaylist(playlistName, notInPlaylist);

            assertFalse(result, "Deve restituire false per traccia assente");
            assertEquals(1, adapter.getTracksFromPlaylist(playlistName).size(),
                    "La playlist non deve essere modificata");
        }

        @Test
        @DisplayName("removeTrackFromPlaylist con track null deve essere un no-op e restituire false")
        public void removeTrack_null_shouldReturnFalse() {
            Track track = adapter.getAllTracks().get(0);
            adapter.addTracksToPlaylist(playlistName, List.of(track));

            boolean result = adapter.removeTrackFromPlaylist(playlistName, null);

            assertFalse(result);
            assertEquals(1, adapter.getTracksFromPlaylist(playlistName).size());
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se la playlist non esiste")
        @SuppressWarnings("java:S2201")
        public void removeTrack_unknownPlaylist_shouldThrow() {
            Track track = adapter.getAllTracks().get(0);

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.removeTrackFromPlaylist("Inesistente", track));
        }
    }

    // =========================================================================
    // deletePlaylist() — US-05b
    // =========================================================================

    @Nested
    @DisplayName("deletePlaylist()")
    public class DeletePlaylistTests {

        private static final String PLAYLIST_NAME = "Rock Classics";

        private void assertPlaylistExists(String name) {
            assertNotNull(adapter.getPlaylistByName(name),
                    "La playlist \"" + name + "\" dovrebbe esistere");
        }

        private void assertPlaylistDoesNotExist(String name) {
            assertNull(adapter.getPlaylistByName(name),
                    "La playlist \"" + name + "\" non dovrebbe esistere");
        }

        @Test
        @DisplayName("dovrebbe eliminare una playlist esistente dalla collezione")
        public void deletePlaylist_existing_shouldRemove() {
            adapter.createPlaylist(PLAYLIST_NAME);
            assertPlaylistExists(PLAYLIST_NAME);

            adapter.deletePlaylist(PLAYLIST_NAME);

            assertPlaylistDoesNotExist(PLAYLIST_NAME);
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se la playlist non esiste")
        public void deletePlaylist_notExisting_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.deletePlaylist("Inesistente"));
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se la collezione è vuota")
        public void deletePlaylist_emptyCollection_shouldThrow() {
            assertEquals(0, playlistManager.getPlaylistCount(),
                    "La collezione deve essere inizialmente vuota");

            assertThrows(IllegalArgumentException.class,
                    () -> adapter.deletePlaylist(PLAYLIST_NAME));
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se il nome è null")
        public void deletePlaylist_nullName_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.deletePlaylist(null));
        }

        @Test
        @DisplayName("dovrebbe eliminare solo la playlist specificata, lasciando le altre intatte")
        public void deletePlaylist_shouldNotAffectOtherPlaylists() {
            adapter.createPlaylist(PLAYLIST_NAME);
            adapter.createPlaylist("My Playlist");

            adapter.deletePlaylist(PLAYLIST_NAME);

            assertPlaylistDoesNotExist(PLAYLIST_NAME);
            assertPlaylistExists("My Playlist");
        }
    }

    // =========================================================================
    // Gestione observer
    // =========================================================================

    @Nested
    @DisplayName("Gestione observer")
    public class ObserverManagementTests {

        @Test
        @DisplayName("addObserver(null) dovrebbe lanciare NullPointerException")
        public void addObserver_null_throws() {
            Exception ex = assertThrows(NullPointerException.class, () -> adapter.addObserver(null));
            assertNotNull(ex);
        }

        @Test
        @DisplayName("removeObserver(null) dovrebbe lanciare NullPointerException")
        public void removeObserver_null_throws() {
            Exception ex = assertThrows(NullPointerException.class, () -> adapter.removeObserver(null));
            assertNotNull(ex);
        }

        @Test
        @DisplayName("non dovrebbe notificare un observer dopo la sua rimozione")
        public void removedObserver_isNotNotified() {
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);
            adapter.removeObserver(observer);

            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("dovrebbe proteggere dai duplicati: un observer registrato due volte è notificato una sola volta")
        public void duplicateObserver_isNotifiedOnce() {
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);
            adapter.addObserver(observer);

            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("removeObserver su un observer mai registrato non dovrebbe lanciare eccezioni")
        public void removeObserver_unknown_isSilentlyIgnored() {
            CatalogObserver observer = mock(CatalogObserver.class);
            assertDoesNotThrow(() -> adapter.removeObserver(observer));
        }
    }
}
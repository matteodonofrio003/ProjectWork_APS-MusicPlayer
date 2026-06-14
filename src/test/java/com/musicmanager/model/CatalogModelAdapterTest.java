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
import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;
import com.musicmanager.model.filter_strategies.TagFilterStrategy;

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
    // reorderTrackInPlaylist() — US-22
    // =========================================================================

    @Nested
    @DisplayName("reorderTrackInPlaylist()")
    public class ReorderTrackInPlaylistTests {

        private String playlistName;

        @BeforeEach
        public void setUpPlaylist() {
            playlistName = "Reorder Playlist";
            adapter.createPlaylist(playlistName);
            catalog.addTrack("Track 1", "Author", 200, "Pop", 2020);
            catalog.addTrack("Track 2", "Author", 200, "Pop", 2020);
            catalog.addTrack("Track 3", "Author", 200, "Pop", 2020);
            
            adapter.addTracksToPlaylist(playlistName, adapter.getAllTracks());
        }

        @Test
        @DisplayName("dovrebbe delegare il riordinamento alla playlist corretta")
        public void reorderTrack_valid_shouldReorderInPlaylist() {
            adapter.reorderTrackInPlaylist(playlistName, 0, 2);

            List<Track> tracks = adapter.getTracksFromPlaylist(playlistName);
            assertEquals("Track 2", tracks.get(0).getTitle());
            assertEquals("Track 3", tracks.get(1).getTitle());
            assertEquals("Track 1", tracks.get(2).getTitle());
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se playlistName è null")
        public void reorderTrack_nullPlaylistName_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.reorderTrackInPlaylist(null, 0, 1));
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se la playlist non esiste")
        public void reorderTrack_unknownPlaylist_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.reorderTrackInPlaylist("Inesistente", 0, 1));
        }
    }

    // =========================================================================
    // Gestione tag (addTagToTrack / removeTagFromTrack) — US-20 T20.4
    // =========================================================================

    @Nested
    @DisplayName("Gestione tag (addTagToTrack / removeTagFromTrack)")
    public class TagManagementTests {

        private Track track;

        @BeforeEach
        public void setUpTrack() {
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            track = adapter.getAllTracks().get(0);
        }

        @Test
        @DisplayName("addTagToTrack con un nuovo tag muta lo stato e notifica gli observer una sola volta")
        public void givenNewTag_whenAddTagToTrack_thenStoresTagAndNotifiesObserverOnce() {
            // Arrange
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            boolean changed = adapter.addTagToTrack(track, VisualTag.FAVORITE);

            // Assert
            assertTrue(changed, "L'aggiunta di un nuovo tag deve restituire true");
            assertTrue(track.getTags().contains(VisualTag.FAVORITE));
            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("addTagToTrack con un tag già presente non muta lo stato né notifica gli observer")
        public void givenExistingTag_whenAddTagToTrackAgain_thenObserverIsNotNotified() {
            // Arrange: il tag è già presente prima di registrare l'observer
            adapter.addTagToTrack(track, VisualTag.FAVORITE);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            boolean changed = adapter.addTagToTrack(track, VisualTag.FAVORITE);

            // Assert
            assertFalse(changed, "Un tag duplicato deve restituire false");
            assertEquals(1, track.getTags().size(), "Non deve essere aggiunto un secondo tag");
            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("removeTagFromTrack con un tag presente muta lo stato e notifica una sola volta")
        public void givenExistingTag_whenRemoveTagFromTrack_thenRemovesAndNotifiesOnce() {
            // Arrange
            adapter.addTagToTrack(track, VisualTag.EXPLICIT);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            boolean changed = adapter.removeTagFromTrack(track, VisualTag.EXPLICIT);

            // Assert
            assertTrue(changed, "La rimozione di un tag presente deve restituire true");
            assertFalse(track.getTags().contains(VisualTag.EXPLICIT));
            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("removeTagFromTrack con un tag inesistente non muta lo stato né notifica gli observer")
        public void givenAbsentTag_whenRemoveTagFromTrack_thenObserverIsNotNotified() {
            // Arrange: nessun tag presente
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            boolean changed = adapter.removeTagFromTrack(track, VisualTag.NEW_RELEASE);

            // Assert
            assertFalse(changed, "La rimozione di un tag assente deve restituire false");
            assertTrue(track.getTags().isEmpty(), "L'insieme dei tag non deve essere modificato");
            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("addTagToTrack con traccia null solleva NullPointerException")
        public void givenNullTrack_whenAddTagToTrack_thenThrowsNullPointerException() {
            // Act + Assert
            assertThrows(NullPointerException.class, () -> adapter.addTagToTrack(null, VisualTag.FAVORITE));
        }

        @Test
        @DisplayName("addTagToTrack con tag null solleva IllegalArgumentException (delega all'entità)")
        public void givenNullTag_whenAddTagToTrack_thenThrowsIllegalArgumentException() {
            // Act + Assert
            assertThrows(IllegalArgumentException.class, () -> adapter.addTagToTrack(track, null));
        }
    }

    // =========================================================================
    // generatePlaylist() con TagFilterStrategy — US-21 T21.3
    // =========================================================================

    @Nested
    @DisplayName("generatePlaylist() con TagFilterStrategy")
    public class GeneratePlaylistByTagTests {

        @BeforeEach
        public void setUpCatalog() {
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
        }

        @Test
        @DisplayName("genera una playlist con i soli brani che possiedono il tag target")
        public void givenTracksWithTag_whenGenerateByTag_thenPlaylistContainsOnlyTaggedTracks() {
            // Arrange: solo la prima traccia viene marcata come FAVORITE
            Track favorite = adapter.getAllTracks().get(0);
            adapter.addTagToTrack(favorite, VisualTag.FAVORITE);

            // Act
            Playlist generated = adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

            // Assert
            assertEquals(1, generated.getTracks().size());
            assertEquals("Bohemian Rhapsody", generated.getTracks().get(0).getTitle());
        }

        @Test
        @DisplayName("TAG MULTIPLI: un brano con FAVORITE+EXPLICIT è incluso filtrando per uno qualunque dei due")
        public void givenTrackWithMultipleTags_whenGenerateByEitherTag_thenTrackIsIncluded() {
            // Arrange: la prima traccia possiede due tag
            Track multiTag = adapter.getAllTracks().get(0);
            adapter.addTagToTrack(multiTag, VisualTag.FAVORITE);
            adapter.addTagToTrack(multiTag, VisualTag.EXPLICIT);

            // Act
            Playlist byFavorite = adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));
            Playlist byExplicit = adapter.generatePlaylist("Espliciti", new TagFilterStrategy(VisualTag.EXPLICIT));

            // Assert
            assertTrue(byFavorite.getTracks().contains(multiTag), "Deve comparire filtrando per FAVORITE");
            assertTrue(byExplicit.getTracks().contains(multiTag), "Deve comparire filtrando per EXPLICIT");
        }

        @Test
        @DisplayName("BOUNDARY - tag non assegnato: nessun brano ha il tag → IllegalArgumentException e nessuna playlist creata")
        public void givenNoTrackWithTag_whenGenerateByTag_thenThrowsAndDoesNotCreatePlaylist() {
            // Arrange: nessuna traccia possiede il tag NEW_RELEASE

            // Act + Assert
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.generatePlaylist("Novità", new TagFilterStrategy(VisualTag.NEW_RELEASE)));
            assertNull(adapter.getPlaylistByName("Novità"),
                    "Una generazione fallita non deve lasciare playlist orfane");
        }
    }

    // =========================================================================
    // Playlist dinamiche basate su tag — sincronizzazione automatica
    // =========================================================================

    @Nested
    @DisplayName("Playlist dinamiche basate su tag")
    public class DynamicTagPlaylistTests {

        private Track track1;
        private Track track2;
        private Track track3;

        @BeforeEach
        public void setUpCatalog() {
            adapter.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            adapter.addTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971);
            track1 = adapter.getAllTracks().get(0);
            track2 = adapter.getAllTracks().get(1);
            track3 = adapter.getAllTracks().get(2);
        }

        @Test
        @DisplayName("una playlist generata da tag è marcata come dinamica sul tag")
        public void generateByTag_marksPlaylistAsDynamic() {
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);

            Playlist playlist = adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

            assertTrue(playlist.isDynamic(), "La playlist generata da tag deve essere dinamica");
            assertEquals(VisualTag.FAVORITE, playlist.getTagCriterion());
        }

        @Test
        @DisplayName("taggando un nuovo brano dopo la generazione, questo entra automaticamente nella playlist")
        public void addTagAfterGeneration_addsTrackToDynamicPlaylist() {
            // Arrange: la playlist nasce con i soli track1 e track2
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);
            adapter.addTagToTrack(track2, VisualTag.FAVORITE);
            adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));
            assertEquals(2, adapter.getTracksFromPlaylist("Preferiti").size());

            // Act: marchiamo un terzo brano col tag preferito
            adapter.addTagToTrack(track3, VisualTag.FAVORITE);

            // Assert: il terzo brano è confluito nella playlist
            List<Track> tracks = adapter.getTracksFromPlaylist("Preferiti");
            assertEquals(3, tracks.size(), "Il nuovo brano taggato deve entrare nella playlist dinamica");
            assertTrue(tracks.contains(track3));
        }

        @Test
        @DisplayName("togliendo il tag a un brano, questo esce automaticamente dalla playlist dinamica")
        public void removeTag_removesTrackFromDynamicPlaylist() {
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);
            adapter.addTagToTrack(track2, VisualTag.FAVORITE);
            adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

            adapter.removeTagFromTrack(track1, VisualTag.FAVORITE);

            List<Track> tracks = adapter.getTracksFromPlaylist("Preferiti");
            assertEquals(1, tracks.size(), "Il brano a cui è stato tolto il tag deve uscire dalla playlist");
            assertFalse(tracks.contains(track1));
            assertTrue(tracks.contains(track2));
        }

        @Test
        @DisplayName("la sincronizzazione riguarda solo il tag della playlist, non altri tag")
        public void dynamicSync_isScopedToTheCriterionTag() {
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);
            adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

            // Un tag diverso non deve far entrare il brano nella playlist FAVORITE
            adapter.addTagToTrack(track2, VisualTag.EXPLICIT);

            List<Track> tracks = adapter.getTracksFromPlaylist("Preferiti");
            assertEquals(1, tracks.size(), "Solo il tag criterio governa l'appartenenza");
            assertFalse(tracks.contains(track2));
        }

        @Test
        @DisplayName("le playlist statiche (es. generate per genere) non vengono toccate dai tag")
        public void staticPlaylist_isNotAffectedByTagChanges() {
            com.musicmanager.model.filter_strategies.GenreFilterStrategy genre =
                    new com.musicmanager.model.filter_strategies.GenreFilterStrategy("Pop");
            Playlist pop = adapter.generatePlaylist("Solo Pop", genre);
            assertFalse(pop.isDynamic(), "Una playlist per genere deve restare statica");

            // Taggare un brano Rock non deve aggiungerlo alla playlist Pop statica
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);

            assertEquals(1, adapter.getTracksFromPlaylist("Solo Pop").size());
        }

        @Test
        @DisplayName("ri-taggare un brano già presente non crea duplicati nella playlist dinamica")
        public void reAddingTag_doesNotDuplicateInDynamicPlaylist() {
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);
            adapter.generatePlaylist("Preferiti", new TagFilterStrategy(VisualTag.FAVORITE));

            // Aggiungere un secondo brano e poi togliere/rimettere il tag al primo
            adapter.addTagToTrack(track2, VisualTag.FAVORITE);
            adapter.removeTagFromTrack(track1, VisualTag.FAVORITE);
            adapter.addTagToTrack(track1, VisualTag.FAVORITE);

            List<Track> tracks = adapter.getTracksFromPlaylist("Preferiti");
            assertEquals(2, tracks.size(), "Nessun duplicato deve comparire nella playlist");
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
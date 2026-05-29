package com.musicmanager.model;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.ITrack;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Test suite per {@link CatalogModelAdapter}.
 *
 * <p>Verifica che l'adapter (1) traduca correttamente le tracce del
 * {@link Catalog} nel contratto {@link ITrack} richiesto dal layer di
 * presentazione, applicando i bridge method del Model, e (2) gestisca il
 * pattern Observer assente nel {@code Catalog}, notificando gli observer
 * ad ogni mutazione dello stato.</p>
 *
 * <p>Si usa un {@code Catalog} reale (l'adapter è un wrapper sottile, non
 * ha senso mockarlo) e un mock Mockito per {@link CatalogObserver}.
 * I test seguono il pattern AAA (Arrange-Act-Assert).</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — integrazione US-01 + US-02
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CatalogModelAdapter Test Suite")
class CatalogModelAdapterTest {

    private Catalog catalog;
    private CatalogModelAdapter adapter;

    @BeforeEach
    void setUp() {
        catalog = new Catalog();
        adapter = new CatalogModelAdapter(catalog);
    }

    // =========================================================================
    // Constructor
    // =========================================================================

    @Nested
    @DisplayName("Constructor")
    class ConstructorTests {

        @Test
        @DisplayName("dovrebbe lanciare NullPointerException se il Catalog è null")
        void constructor_shouldThrowIfCatalogIsNull() {
            assertThrows(NullPointerException.class, () -> new CatalogModelAdapter(null));
        }
    }

    // =========================================================================
    // getAllTracks()
    // =========================================================================

    @Nested
    @DisplayName("getAllTracks()")
    class GetAllTracksTests {

        @Test
        @DisplayName("dovrebbe restituire una lista vuota per un catalogo nuovo")
        void getAllTracks_emptyCatalog_returnsEmptyList() {
            assertTrue(adapter.getAllTracks().isEmpty());
        }

        @Test
        @DisplayName("dovrebbe esporre le tracce del Catalog come ITrack con il mapping corretto dei bridge method")
        void getAllTracks_mapsDomainGettersToITrackContract() {
            // Arrange
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);

            // Act
            List<ITrack> tracks = adapter.getAllTracks();

            // Assert
            assertEquals(1, tracks.size());
            ITrack track = tracks.get(0);
            assertEquals("Bohemian Rhapsody", track.getTitle());
            assertEquals("Queen", track.getArtist());          // bridge da getAuthor()
            assertEquals(354, track.getDurationSeconds());     // bridge da getDuration()
            assertEquals("Rock", track.getGenre());
            assertEquals(1975, track.getReleaseYear());        // bridge da getYear()
        }

        @Test
        @DisplayName("dovrebbe riflettere tutte le tracce presenti nel catalogo")
        void getAllTracks_returnsAllTracks() {
            // Arrange
            catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
            catalog.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Act & Assert
            assertEquals(2, adapter.getAllTracks().size());
        }

        @Test
        @DisplayName("dovrebbe restituire una lista non modificabile")
        void getAllTracks_returnsUnmodifiableList() {
            List<ITrack> tracks = adapter.getAllTracks();
            assertThrows(UnsupportedOperationException.class, () -> tracks.add(null));
        }
    }

    // =========================================================================
    // addTrack() — delega + notifica
    // =========================================================================

    @Nested
    @DisplayName("addTrack()")
    class AddTrackTests {

        @Test
        @DisplayName("dovrebbe delegare al Catalog rendendo la traccia visibile in getAllTracks()")
        void addTrack_delegatesToCatalog() {
            // Act
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Assert
            assertEquals(1, adapter.getAllTracks().size());
            assertEquals("Billie Jean", adapter.getAllTracks().get(0).getTitle());
        }

        @Test
        @DisplayName("dovrebbe notificare gli observer registrati una volta per aggiunta")
        void addTrack_notifiesRegisteredObservers() {
            // Arrange
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Assert
            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("la notifica dovrebbe contenere lo stato aggiornato del catalogo")
        void addTrack_notificationCarriesUpdatedState() {
            // Arrange
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<ITrack>> captor = ArgumentCaptor.forClass(List.class);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Assert
            verify(observer).onCatalogUpdated(captor.capture());
            List<ITrack> notified = captor.getValue();
            assertEquals(1, notified.size());
            assertEquals("Billie Jean", notified.get(0).getTitle());
        }

        @Test
        @DisplayName("in caso di traccia duplicata non dovrebbe modificare lo stato né notificare")
        void addTrack_duplicate_doesNotMutateNorNotify() {
            // Arrange
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);

            // Act & Assert — il Catalog rifiuta i duplicati
            assertThrows(IllegalArgumentException.class,
                    () -> adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982));
            assertEquals(1, adapter.getAllTracks().size());
            verify(observer, never()).onCatalogUpdated(anyList());
        }
    }

    // =========================================================================
    // Gestione observer
    // =========================================================================

    @Nested
    @DisplayName("Gestione observer")
    class ObserverManagementTests {

        @Test
        @DisplayName("addObserver(null) dovrebbe lanciare NullPointerException")
        void addObserver_null_throws() {
            assertThrows(NullPointerException.class, () -> adapter.addObserver(null));
        }

        @Test
        @DisplayName("removeObserver(null) dovrebbe lanciare NullPointerException")
        void removeObserver_null_throws() {
            assertThrows(NullPointerException.class, () -> adapter.removeObserver(null));
        }

        @Test
        @DisplayName("non dovrebbe notificare un observer dopo la sua rimozione")
        void removedObserver_isNotNotified() {
            // Arrange
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);
            adapter.removeObserver(observer);

            // Act
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Assert
            verify(observer, never()).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("dovrebbe proteggere dai duplicati: un observer registrato due volte è notificato una sola volta")
        void duplicateObserver_isNotifiedOnce() {
            // Arrange
            CatalogObserver observer = mock(CatalogObserver.class);
            adapter.addObserver(observer);
            adapter.addObserver(observer); // registrazione duplicata: deve essere ignorata

            // Act
            adapter.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);

            // Assert
            verify(observer, times(1)).onCatalogUpdated(anyList());
        }

        @Test
        @DisplayName("removeObserver su un observer mai registrato non dovrebbe lanciare eccezioni")
        void removeObserver_unknown_isSilentlyIgnored() {
            CatalogObserver observer = mock(CatalogObserver.class);
            assertDoesNotThrow(() -> adapter.removeObserver(observer));
        }
    }
}

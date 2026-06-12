package com.musicmanager.model.filter_strategies;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.model.entities.Track;

/**
 * Test suite per le strategie di filtraggio dei brani
 * ({@link TrackFilterStrategy} e implementazioni concrete).
 */
@DisplayName("TrackFilterStrategy Test Suite")
public class TrackFilterStrategyTest {

    private List<Track> catalogTracks;

    @BeforeEach
    public void setUp() {
        catalogTracks = new ArrayList<>();
        catalogTracks.add(new ProxyTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975, null));
        catalogTracks.add(new ProxyTrack("Hotel California", "Eagles", 390, "Rock", 1976, null));
        catalogTracks.add(new ProxyTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971, null));
        catalogTracks.add(new ProxyTrack("Like a Rolling Stone", "Bob Dylan", 369, "Folk Rock", 1965, null));
        catalogTracks.add(new ProxyTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982, null));
        catalogTracks.add(new ProxyTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991, null));
        catalogTracks.add(new ProxyTrack("Hey Jude", "The Beatles", 431, "Rock", 1968, null));
    }

    // GenreFilterStrategy
    @Nested
    @DisplayName("GenreFilterStrategy")
    public class GenreFilterStrategyTests {

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se il genere è null")
        public void constructor_nullGenre_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> new GenreFilterStrategy(null));
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException se il genere è vuoto")
        public void constructor_emptyGenre_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> new GenreFilterStrategy("   "));
        }

        @Test
        @DisplayName("dovrebbe filtrare per genere esatto (case-insensitive)")
        public void filter_exactGenre_shouldReturnMatching() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Pop");

            List<Track> result = strategy.filter(catalogTracks);

            assertEquals(1, result.size(), "Solo 'Billie Jean' è Pop");
            assertEquals("Billie Jean", result.get(0).getTitle());
        }

        @Test
        @DisplayName("cercando 'Rock' dovrebbe includere anche 'Soft Rock' e 'Folk Rock'")
        public void filter_partialGenre_shouldIncludeSubGenres() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            List<Track> result = strategy.filter(catalogTracks);

            // Rock (3) + Soft Rock (1) + Folk Rock (1) = 5
            assertEquals(5, result.size(),
                    "Deve includere Rock, Soft Rock e Folk Rock");
        }

        @Test
        @DisplayName("cercando 'Soft Rock' dovrebbe restituire solo le tracce Soft Rock")
        public void filter_specificSubGenre_shouldReturnOnlyExactSubGenre() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Soft Rock");

            List<Track> result = strategy.filter(catalogTracks);

            assertEquals(1, result.size(), "Solo 'Imagine' è Soft Rock");
            assertEquals("Imagine", result.get(0).getTitle());
        }

        @Test
        @DisplayName("il confronto deve essere case-insensitive")
        public void filter_caseInsensitive_shouldMatch() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("rock");

            List<Track> result = strategy.filter(catalogTracks);

            assertEquals(5, result.size(),
                    "Il filtro 'rock' (minuscolo) deve funzionare come 'Rock'");
        }

        @Test
        @DisplayName("genere inesistente dovrebbe restituire una lista vuota")
        public void filter_nonExistentGenre_shouldReturnEmpty() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Jazz");

            List<Track> result = strategy.filter(catalogTracks);

            assertTrue(result.isEmpty(),
                    "Nessuna traccia Jazz nel catalogo: la lista deve essere vuota");
        }

        @Test
        @DisplayName("filtrare una lista vuota dovrebbe restituire una lista vuota")
        public void filter_emptyList_shouldReturnEmpty() {
            GenreFilterStrategy strategy = new GenreFilterStrategy("Rock");

            List<Track> result = strategy.filter(Collections.emptyList());

            assertTrue(result.isEmpty());
        }
    }

    // YearFilterStrategy
    @Nested
    @DisplayName("YearFilterStrategy")
    public class YearFilterStrategyTests {

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException per anno <= 1800")
        public void constructor_tooOldYear_shouldThrow() {
            assertThrows(IllegalArgumentException.class,
                    () -> new YearFilterStrategy(1800));
        }

        @Test
        @DisplayName("dovrebbe lanciare IllegalArgumentException per anno futuro")
        public void constructor_futureYear_shouldThrow() {
            int futureYear = java.time.Year.now().getValue() + 1;
            assertThrows(IllegalArgumentException.class,
                    () -> new YearFilterStrategy(futureYear));
        }

        @Test
        @DisplayName("dovrebbe filtrare per anno esatto restituendo solo le tracce corrispondenti")
        public void filter_exactYear_shouldReturnMatching() {
            YearFilterStrategy strategy = new YearFilterStrategy(1975);

            List<Track> result = strategy.filter(catalogTracks);

            assertEquals(1, result.size(), "Solo 'Bohemian Rhapsody' è del 1975");
            assertEquals("Bohemian Rhapsody", result.get(0).getTitle());
        }

        @Test
        @DisplayName("anno senza tracce dovrebbe restituire una lista vuota")
        public void filter_yearWithNoTracks_shouldReturnEmpty() {
            YearFilterStrategy strategy = new YearFilterStrategy(2000);

            List<Track> result = strategy.filter(catalogTracks);

            assertTrue(result.isEmpty(),
                    "Nessuna traccia del 2000 nel catalogo");
        }

        @Test
        @DisplayName("filtrare una lista vuota dovrebbe restituire una lista vuota")
        public void filter_emptyList_shouldReturnEmpty() {
            YearFilterStrategy strategy = new YearFilterStrategy(1975);

            List<Track> result = strategy.filter(Collections.emptyList());

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("dovrebbe restituire più tracce se condividono lo stesso anno")
        public void filter_multipleTracksWithSameYear_shouldReturnAll() {
            // Aggiungiamo un'altra traccia del 1975
            catalogTracks.add(new ProxyTrack("Love Of My Life", "Queen", 219, "Rock", 1975, null));
            YearFilterStrategy strategy = new YearFilterStrategy(1975);

            List<Track> result = strategy.filter(catalogTracks);

            assertEquals(2, result.size(), "Ci sono 2 tracce del 1975");
        }
    }
}

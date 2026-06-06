package com.musicmanager.model.playback.strategy;

import com.musicmanager.model.playback.PlaybackEngine;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.Mockito.mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.musicmanager.model.entities.Track;

/**
 * Test suite per {@link SequentialStrategy} (Task T13.4).
 *
 * <p>Verifica in <strong>totale isolamento</strong> la logica della
 * riproduzione sequenziale: non viene istanziato il {@link PlaybackEngine}
 * (Context) — se ne riusa solo la costante {@link PlaybackEngine#NO_TRACK_INDEX}
 * — e le tracce sono mock Mockito, così da non dipendere dall'implementazione
 * concreta dell'entità {@link Track}.</p>
 *
 * <p>Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("SequentialStrategy — riproduzione sequenziale (T13.4)")
public class SequentialStrategyTest {

    /** Indice convenzionale di "riproduzione non iniziata" (riuso dal Context). */
    private static final int NO_TRACK_INDEX = PlaybackEngine.NO_TRACK_INDEX;
    private static final int FIRST_TRACK_INDEX = 0;
    private static final int MIDDLE_TRACK_INDEX = 1;
    private static final int SINGLE_QUEUE_SIZE = 1;
    private static final int TRIPLE_QUEUE_SIZE = 3;
    private static final int ARBITRARY_INDEX = 5;

    private SequentialStrategy strategy;

    @BeforeEach
    public void setUp() {
        strategy = new SequentialStrategy();
    }

    /**
     * Crea una coda di {@code size} tracce mock, distinte per identità di
     * riferimento (sufficiente a verificare la posizione restituita). La lista
     * è immutabile: dimostra implicitamente che la strategia tratta la coda in
     * sola lettura.
     */
    private static List<Track> mockQueueOf(int size) {
        Track[] tracks = new Track[size];
        for (int i = 0; i < size; i++) {
            tracks[i] = mock(Track.class);
        }
        return List.of(tracks);
    }

    // =========================================================================
    // T13.4.1 — Ordine sequenziale
    // =========================================================================

    @Nested
    @DisplayName("Ordine sequenziale (T13.4.1)")
    public class SequentialOrderTests {

        @Test
        @DisplayName("currentIndex = NO_TRACK_INDEX → restituisce la prima traccia (indice 0)")
        public void nextTrack_whenPlaybackNotStarted_returnsFirstTrack() {
            // Arrange
            List<Track> queue = mockQueueOf(TRIPLE_QUEUE_SIZE);

            // Act
            Optional<Track> result = strategy.nextTrack(queue, NO_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent(),
                    "Con riproduzione non iniziata deve esistere una traccia successiva");
            assertEquals(queue.get(FIRST_TRACK_INDEX), result.get(),
                    "La prima traccia da riprodurre deve essere quella all'indice 0");
        }

        @Test
        @DisplayName("currentIndex all'inizio (0) → restituisce la seconda traccia (indice 1)")
        public void nextTrack_whenAtFirstTrack_returnsSecondTrack() {
            // Arrange
            List<Track> queue = mockQueueOf(TRIPLE_QUEUE_SIZE);

            // Act
            Optional<Track> result = strategy.nextTrack(queue, FIRST_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent());
            assertEquals(queue.get(FIRST_TRACK_INDEX + 1), result.get(),
                    "Deve restituire la traccia immediatamente successiva alla prima");
        }

        @Test
        @DisplayName("currentIndex in mezzo alla coda (1 su 3) → restituisce la traccia a currentIndex + 1")
        public void nextTrack_whenInMiddleOfQueue_returnsNextTrack() {
            // Arrange
            List<Track> queue = mockQueueOf(TRIPLE_QUEUE_SIZE);

            // Act
            Optional<Track> result = strategy.nextTrack(queue, MIDDLE_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent());
            assertEquals(queue.get(MIDDLE_TRACK_INDEX + 1), result.get(),
                    "Deve restituire la traccia all'indice currentIndex + 1");
        }
    }

    // =========================================================================
    // T13.4.2 — Comportamento a fine coda
    // =========================================================================

    @Nested
    @DisplayName("Comportamento a fine coda (T13.4.2)")
    public class EndOfQueueTests {

        @Test
        @DisplayName("currentIndex = ultimo elemento → Optional.empty()")
        public void nextTrack_whenAtLastTrack_returnsEmpty() {
            // Arrange
            List<Track> queue = mockQueueOf(TRIPLE_QUEUE_SIZE);
            int lastIndex = queue.size() - 1;

            // Act
            Optional<Track> result = strategy.nextTrack(queue, lastIndex);

            // Assert
            assertFalse(result.isPresent(),
                    "A fine coda la riproduzione sequenziale è terminata: nessuna traccia successiva");
        }
    }

    // =========================================================================
    // T13.4.3 — Playlist vuota (boundary case)
    // =========================================================================

    @Nested
    @DisplayName("Playlist vuota (T13.4.3)")
    public class EmptyQueueTests {

        @Test
        @DisplayName("coda vuota + NO_TRACK_INDEX → Optional.empty()")
        public void nextTrack_whenQueueEmptyAndNotStarted_returnsEmpty() {
            // Arrange
            List<Track> emptyQueue = List.of();

            // Act
            Optional<Track> result = strategy.nextTrack(emptyQueue, NO_TRACK_INDEX);

            // Assert
            assertTrue(result.isEmpty(), "Una coda vuota non può fornire alcuna traccia");
        }

        @Test
        @DisplayName("coda vuota + indice arbitrario → Optional.empty()")
        public void nextTrack_whenQueueEmptyAndArbitraryIndex_returnsEmpty() {
            // Arrange
            List<Track> emptyQueue = List.of();

            // Act
            Optional<Track> result = strategy.nextTrack(emptyQueue, ARBITRARY_INDEX);

            // Assert
            assertTrue(result.isEmpty(),
                    "Con coda vuota il risultato deve essere vuoto a prescindere dall'indice");
        }
    }

    // =========================================================================
    // T13.4.4 — Playlist con singola traccia (boundary case)
    // =========================================================================

    @Nested
    @DisplayName("Playlist con singola traccia (T13.4.4)")
    public class SingleTrackQueueTests {

        @Test
        @DisplayName("singola traccia + NO_TRACK_INDEX → restituisce l'unica traccia")
        public void nextTrack_singleTrack_whenNotStarted_returnsTheOnlyTrack() {
            // Arrange
            List<Track> queue = mockQueueOf(SINGLE_QUEUE_SIZE);

            // Act
            Optional<Track> result = strategy.nextTrack(queue, NO_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent(), "La prima (e unica) traccia deve essere riprodotta");
            assertEquals(queue.get(FIRST_TRACK_INDEX), result.get());
        }

        @Test
        @DisplayName("singola traccia + currentIndex = 0 (già in riproduzione) → Optional.empty()")
        public void nextTrack_singleTrack_whenAlreadyPlaying_returnsEmpty() {
            // Arrange
            List<Track> queue = mockQueueOf(SINGLE_QUEUE_SIZE);

            // Act
            Optional<Track> result = strategy.nextTrack(queue, FIRST_TRACK_INDEX);

            // Assert
            assertFalse(result.isPresent(),
                    "Con una sola traccia già in riproduzione non c'è una traccia successiva");
        }
    }

    // =========================================================================
    // Robustezza (contratto difensivo)
    // =========================================================================

    @Nested
    @DisplayName("Robustezza")
    public class RobustnessTests {

        @Test
        @DisplayName("coda null → NullPointerException")
        public void nextTrack_nullQueue_throwsNullPointerException() {
            // Arrange (nessuno stato da predisporre)

            // Act + Assert
            assertThrows(NullPointerException.class,
                    () -> strategy.nextTrack(null, NO_TRACK_INDEX),
                    "Il contratto difensivo deve rifiutare una coda null");
        }
    }
}

package com.musicmanager.model.playback.strategy;

import com.musicmanager.model.playback.PlaybackEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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
 * Test suite per {@link LoopStrategy} (Task T15.3, US-15).
 *
 * <p>Verifica in <strong>totale isolamento dal Model</strong> la logica di
 * riproduzione in loop: non viene istanziata alcuna classe del package
 * {@code view}, né il {@link PlaybackEngine} (se ne riusa solo la costante
 * {@link PlaybackEngine#NO_TRACK_INDEX}). Le tracce sono semplici token di
 * identità ({@code mock(Track.class)}), così da non dipendere
 * dall'implementazione concreta dell'entità {@link Track}.</p>
 *
 * <p>Per simulare il comportamento del Context senza istanziarlo, l'helper
 * {@link #playSequence(PlaybackStrategy, List, int, int)} rialimenta l'indice
 * corrente con la posizione naturale della traccia restituita
 * ({@code queue.indexOf(track)}), esattamente come fa il motore reale.</p>
 *
 * <p>Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 *
 * @see LoopStrategy
 * @see LoopMode
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("LoopStrategy — riproduzione in loop (T15.3)")
public class LoopStrategyTest {

    /** Indice convenzionale di "riproduzione non iniziata" (riuso dal Context). */
    private static final int NO_TRACK_INDEX = PlaybackEngine.NO_TRACK_INDEX;

    private static final int FIRST_TRACK_INDEX = 0;
    private static final int QUEUE_SIZE = 4;
    /** Posizione di partenza di una riproduzione già avviata. */
    private static final int CURRENT_TRACK_INDEX = 2;
    /** Numero di invocazioni usate per dimostrare la ripetizione "infinita". */
    private static final int REPEATED_INVOCATIONS = 5;

    private List<Track> queue;

    @BeforeEach
    public void setUp() {
        // Coda di tracce fittizie condivisa da tutti i test (DRY).
        queue = mockQueueOf(QUEUE_SIZE);
    }

    // =========================================================================
    // Helper di test
    // =========================================================================

    /**
     * Crea una coda di {@code size} tracce mock, distinte per identità di
     * riferimento. La lista è immutabile: dimostra implicitamente che la
     * strategia tratta la coda in sola lettura.
     */
    private static List<Track> mockQueueOf(int size) {
        Track[] tracks = new Track[size];
        for (int i = 0; i < size; i++) {
            tracks[i] = mock(Track.class);
        }
        return List.of(tracks);
    }

    /**
     * Simula il Context: invoca ripetutamente {@code nextTrack} rialimentando
     * l'indice con la posizione naturale della traccia restituita
     * ({@code queue.indexOf}), come fa {@link PlaybackEngine}. Si ferma in
     * anticipo se la strategia restituisce {@link Optional#empty()}.
     *
     * @param strategy   strategia in prova
     * @param queue      coda di riproduzione
     * @param startIndex indice corrente iniziale
     * @param steps      numero di invocazioni da eseguire
     * @return le tracce prodotte, nell'ordine di riproduzione
     */
    private static List<Track> playSequence(PlaybackStrategy strategy, List<Track> queue, int startIndex, int steps) {
        List<Track> played = new ArrayList<>();
        int currentIndex = startIndex;
        for (int i = 0; i < steps; i++) {
            Optional<Track> next = strategy.nextTrack(queue, currentIndex);
            if (next.isEmpty()) {
                break;
            }
            played.add(next.get());
            currentIndex = queue.indexOf(next.get());
        }
        return played;
    }

    // =========================================================================
    // Scenario 1 — Loop sulla singola traccia (SINGLE_TRACK)
    // =========================================================================

    @Nested
    @DisplayName("Scenario 1 — Loop sulla singola traccia (SINGLE_TRACK)")
    public class SingleTrackLoopTests {

        private LoopStrategy strategy;

        @BeforeEach
        public void setUp() {
            strategy = new LoopStrategy(LoopMode.SINGLE_TRACK);
        }

        /**
         * Verifica il cuore della modalità SINGLE_TRACK: a prescindere dal numero
         * di invocazioni, viene sempre restituita la traccia all'indice corrente.
         */
        @Test
        @DisplayName("invocazioni ripetute → restituisce sempre la traccia all'indice corrente")
        public void nextTrack_repeatsCurrentTrackIndefinitely() {
            // Arrange: riproduzione già avviata sulla traccia CURRENT_TRACK_INDEX

            // Act
            List<Track> played = playSequence(strategy, queue, CURRENT_TRACK_INDEX, REPEATED_INVOCATIONS);

            // Assert
            assertEquals(REPEATED_INVOCATIONS, played.size(),
                    "Ogni invocazione deve produrre una traccia: il loop non termina mai");
            for (Track track : played) {
                assertSame(queue.get(CURRENT_TRACK_INDEX), track,
                        "SINGLE_TRACK deve ripetere sempre e solo la traccia corrente");
            }
        }

        /**
         * Prima dell'avvio della riproduzione anche SINGLE_TRACK parte dalla prima
         * traccia: il caso {@code NO_TRACK_INDEX} è gestito prima della modalità.
         */
        @Test
        @DisplayName("riproduzione non iniziata (NO_TRACK_INDEX) → prima traccia (indice 0)")
        public void nextTrack_notStarted_returnsFirstTrack() {
            // Act
            Optional<Track> result = strategy.nextTrack(queue, NO_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent(), "Prima dell'avvio deve essere restituita una traccia");
            assertSame(queue.get(FIRST_TRACK_INDEX), result.get(),
                    "Senza riproduzione in corso si parte dalla prima traccia");
        }

        /**
         * Difensività: un indice corrente fuori intervallo (es. coda accorciata)
         * viene ricondotto in {@code [0, size)} dal modulo, senza eccezioni.
         */
        @Test
        @DisplayName("indice corrente fuori intervallo → modulo difensivo, nessuna IndexOutOfBoundsException")
        public void nextTrack_currentIndexOutOfRange_isClampedSafely() {
            // Arrange
            int outOfRange = QUEUE_SIZE + 1; // 5 con coda da 4 → 5 % 4 = 1

            // Act
            Optional<Track> result = assertDoesNotThrow(() -> strategy.nextTrack(queue, outOfRange));

            // Assert
            assertTrue(result.isPresent());
            assertSame(queue.get(outOfRange % QUEUE_SIZE), result.get(),
                    "Il modulo difensivo riconduce l'indice fuori range in [0, size)");
        }
    }

    // =========================================================================
    // Scenario 2 — Loop sull'intera coda (ENTIRE_QUEUE)
    // =========================================================================

    @Nested
    @DisplayName("Scenario 2 — Loop sull'intera coda (ENTIRE_QUEUE)")
    public class EntireQueueLoopTests {

        private LoopStrategy strategy;

        @BeforeEach
        public void setUp() {
            strategy = new LoopStrategy(LoopMode.ENTIRE_QUEUE);
        }

        /**
         * Cuore della modalità ENTIRE_QUEUE: dall'ultima traccia la successiva
         * chiamata riparte in modo circolare dalla traccia di indice 0.
         */
        @Test
        @DisplayName("dall'ultima traccia → wrap-around alla traccia di indice 0")
        public void nextTrack_fromLastTrack_wrapsToFirst() {
            // Arrange
            int lastIndex = QUEUE_SIZE - 1;

            // Act
            Optional<Track> result = strategy.nextTrack(queue, lastIndex);

            // Assert
            assertTrue(result.isPresent(), "Su coda non vuota il risultato non è mai vuoto");
            assertSame(queue.get(FIRST_TRACK_INDEX), result.get(),
                    "Raggiunta la fine, ENTIRE_QUEUE riparte circolarmente dall'indice 0");
        }

        @Test
        @DisplayName("in mezzo alla coda → avanza alla traccia immediatamente successiva")
        public void nextTrack_midQueue_advancesSequentially() {
            // Act
            Optional<Track> result = strategy.nextTrack(queue, 1);

            // Assert
            assertTrue(result.isPresent());
            assertSame(queue.get(2), result.get(),
                    "Lontano dalla fine il loop coda si comporta come la riproduzione sequenziale");
        }

        @Test
        @DisplayName("riproduzione non iniziata (NO_TRACK_INDEX) → prima traccia (indice 0)")
        public void nextTrack_notStarted_returnsFirstTrack() {
            // Act
            Optional<Track> result = strategy.nextTrack(queue, NO_TRACK_INDEX);

            // Assert
            assertTrue(result.isPresent());
            assertSame(queue.get(FIRST_TRACK_INDEX), result.get());
        }

        /**
         * Riproduzione prolungata: il loop coda scorre in ordine circolare
         * (0,1,…,N-1,0,1,…) senza mai segnalare la fine.
         */
        @Test
        @DisplayName("riproduzione prolungata → ciclo circolare continuo senza mai Optional.empty()")
        public void nextTrack_loopsCircularlyWithoutEnding() {
            // Arrange: due giri completi più una traccia
            int steps = 2 * QUEUE_SIZE + 1;

            // Act
            List<Track> played = playSequence(strategy, queue, NO_TRACK_INDEX, steps);

            // Assert
            assertEquals(steps, played.size(), "Su coda non vuota il loop coda non deve mai terminare");
            for (int i = 0; i < steps; i++) {
                assertSame(queue.get(i % QUEUE_SIZE), played.get(i),
                        "La sequenza deve seguire l'ordine circolare 0,1,...,N-1,0,... (step " + i + ")");
            }
        }
    }

    // =========================================================================
    // Scenario 3 — Boundary case: playlist vuota e contratto difensivo
    // =========================================================================

    @Nested
    @DisplayName("Scenario 3 — Boundary: playlist vuota e contratto difensivo")
    public class EmptyQueueBoundaryTests {

        /** Indice arbitrario non nullo, per provare la robustezza su coda vuota. */
        private static final int ARBITRARY_INDEX = 3;

        @Test
        @DisplayName("SINGLE_TRACK su coda vuota → Optional.empty() senza IndexOutOfBoundsException")
        public void singleTrack_emptyQueue_returnsEmptySafely() {
            // Arrange
            LoopStrategy strategy = new LoopStrategy(LoopMode.SINGLE_TRACK);
            List<Track> emptyQueue = List.of();

            // Act
            Optional<Track> result = assertDoesNotThrow(() -> strategy.nextTrack(emptyQueue, NO_TRACK_INDEX));

            // Assert
            assertTrue(result.isEmpty(), "Una coda vuota non può fornire alcuna traccia");
        }

        @Test
        @DisplayName("ENTIRE_QUEUE su coda vuota → Optional.empty() senza IndexOutOfBoundsException")
        public void entireQueue_emptyQueue_returnsEmptySafely() {
            // Arrange
            LoopStrategy strategy = new LoopStrategy(LoopMode.ENTIRE_QUEUE);
            List<Track> emptyQueue = List.of();

            // Act
            Optional<Track> result = assertDoesNotThrow(() -> strategy.nextTrack(emptyQueue, NO_TRACK_INDEX));

            // Assert
            assertTrue(result.isEmpty(), "Il loop coda su playlist vuota deve essere sicuro");
        }

        @Test
        @DisplayName("coda vuota + indice arbitrario (entrambe le modalità) → Optional.empty()")
        public void emptyQueue_arbitraryIndex_returnsEmptyInBothModes() {
            // Arrange
            LoopStrategy single = new LoopStrategy(LoopMode.SINGLE_TRACK);
            LoopStrategy entire = new LoopStrategy(LoopMode.ENTIRE_QUEUE);
            List<Track> emptyQueue = List.of();

            // Act + Assert: il controllo "coda vuota" precede ogni calcolo di indice
            assertTrue(assertDoesNotThrow(() -> single.nextTrack(emptyQueue, ARBITRARY_INDEX)).isEmpty());
            assertTrue(assertDoesNotThrow(() -> entire.nextTrack(emptyQueue, ARBITRARY_INDEX)).isEmpty());
        }

        @Test
        @DisplayName("coda null → NullPointerException (contratto difensivo)")
        public void nullQueue_throwsNpe() {
            // Arrange
            LoopStrategy strategy = new LoopStrategy(LoopMode.ENTIRE_QUEUE);

            // Act + Assert
            assertThrows(NullPointerException.class,
                    () -> strategy.nextTrack(null, NO_TRACK_INDEX),
                    "Il contratto difensivo deve rifiutare una coda null");
        }
    }

    // =========================================================================
    // Configurazione della modalità e reset
    // =========================================================================

    @Nested
    @DisplayName("Configurazione della modalità e reset")
    public class ConfigurationAndResetTests {

        @Test
        @DisplayName("costruttore di default → modalità ENTIRE_QUEUE")
        public void defaultConstructor_usesEntireQueue() {
            assertEquals(LoopMode.ENTIRE_QUEUE, new LoopStrategy().getLoopMode());
        }

        @Test
        @DisplayName("costruttore con LoopMode null → NullPointerException")
        public void constructor_nullMode_throwsNpe() {
            assertThrows(NullPointerException.class, () -> new LoopStrategy(null));
        }

        @Test
        @DisplayName("setLoopMode(null) → NullPointerException")
        public void setLoopMode_null_throwsNpe() {
            LoopStrategy strategy = new LoopStrategy();
            assertThrows(NullPointerException.class, () -> strategy.setLoopMode(null));
        }

        @Test
        @DisplayName("toggleMode() alterna SINGLE_TRACK ed ENTIRE_QUEUE")
        public void toggleMode_alternatesBetweenModes() {
            // Arrange
            LoopStrategy strategy = new LoopStrategy(LoopMode.ENTIRE_QUEUE);

            // Act + Assert
            assertEquals(LoopMode.SINGLE_TRACK, strategy.toggleMode());
            assertEquals(LoopMode.ENTIRE_QUEUE, strategy.toggleMode());
        }

        /**
         * Documenta la scelta di T15.1: {@code reset()} è un no-op che preserva la
         * modalità (configurazione utente, non stato di ciclo) e non solleva.
         */
        @Test
        @DisplayName("reset() è un no-op: preserva la modalità configurata e non lancia")
        public void reset_preservesConfiguredMode() {
            // Arrange
            LoopStrategy strategy = new LoopStrategy(LoopMode.SINGLE_TRACK);

            // Act + Assert
            assertDoesNotThrow(strategy::reset);
            assertEquals(LoopMode.SINGLE_TRACK, strategy.getLoopMode(),
                    "reset() non deve modificare la modalità scelta: è configurazione, non stato di ciclo");
        }
    }
}

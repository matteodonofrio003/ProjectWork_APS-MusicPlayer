package com.musicmanager.model.playback.strategy;

import com.musicmanager.model.playback.PlaybackEngine;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
 * Test suite per {@link ShuffleStrategy} (Task T14.3).
 *
 * <p>Verifica in <strong>totale isolamento</strong> la logica della
 * riproduzione casuale: non viene istanziato il {@link PlaybackEngine} (Context)
 * — se ne riusa solo la costante {@link PlaybackEngine#NO_TRACK_INDEX} — e le
 * tracce sono mock Mockito, così da non dipendere dall'implementazione concreta
 * dell'entità {@link Track}.</p>
 *
 * <p>La casualità è resa <strong>deterministica</strong> iniettando un
 * {@link Random} con seed fisso ({@link #FIXED_SEED}) tramite il costruttore
 * dedicato di {@link ShuffleStrategy}: in questo modo la permutazione è
 * riproducibile e i test non sono <em>flaky</em>.</p>
 *
 * <p>Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ShuffleStrategy — riproduzione casuale (T14.3)")
public class ShuffleStrategyTest {

    /** Seed fisso: rende deterministica la permutazione ed evita test flaky. */
    private static final long FIXED_SEED = 42L;

    /** Indice convenzionale di "riproduzione non iniziata" (riuso dal Context). */
    private static final int NO_TRACK_INDEX = PlaybackEngine.NO_TRACK_INDEX;

    private static final int FIRST_TRACK_INDEX = 0;
    private static final int SINGLE_QUEUE_SIZE = 1;
    private static final int MULTI_QUEUE_SIZE = 5;
    private static final int ARBITRARY_INDEX = 2;

    private ShuffleStrategy strategy;

    @BeforeEach
    public void setUp() {
        // Sorgente di casualità deterministica: stessa permutazione a ogni run.
        strategy = new ShuffleStrategy(new Random(FIXED_SEED));
    }

    // =========================================================================
    // Helper di test
    // =========================================================================

    /**
     * Crea una coda di {@code size} tracce mock, distinte per identità di
     * riferimento (sufficiente a verificare copertura e posizione). La lista è
     * immutabile: dimostra implicitamente che la strategia tratta la coda in
     * sola lettura.
     */
    private static List<Track> mockQueueOf(int size) {
        Track[] tracks = new Track[size];
        for (int i = 0; i < size; i++) {
            tracks[i] = mock(Track.class);
        }
        return List.of(tracks);
    }

    /**
     * Esegue un intero ciclo Shuffle invocando {@link ShuffleStrategy#nextTrack}
     * finché non restituisce {@link Optional#empty()}, raccogliendo le tracce
     * prodotte. Riproduce fedelmente il comportamento del Context, che dopo ogni
     * traccia aggiorna l'indice corrente con la posizione naturale della traccia
     * nella coda ({@code queue.indexOf(track)}).
     *
     * <p>Il numero di iterazioni è limitato a {@code queue.size() + 1}: un ciclo
     * corretto termina entro tale soglia, evitando il rischio di loop infinito
     * in caso di regressione.</p>
     *
     * @param queue        coda di riproduzione
     * @param initialIndex indice corrente da cui avviare il ciclo
     * @return le tracce prodotte, nell'ordine di riproduzione
     */
    private List<Track> drainCycle(List<Track> queue, int initialIndex) {
        List<Track> played = new ArrayList<>();
        int currentIndex = initialIndex;
        for (int i = 0; i <= queue.size(); i++) {
            Optional<Track> next = strategy.nextTrack(queue, currentIndex);
            if (next.isEmpty()) {
                return played;
            }
            Track track = next.get();
            played.add(track);
            currentIndex = queue.indexOf(track);
        }
        return played;
    }

    /** Avvia il ciclo dalla condizione di "riproduzione non iniziata". */
    private List<Track> drainCycle(List<Track> queue) {
        return drainCycle(queue, NO_TRACK_INDEX);
    }

    // =========================================================================
    // T14.3.1 — Copertura e assenza di ripetizioni
    // =========================================================================

    @Nested
    @DisplayName("Copertura e assenza di ripetizioni")
    public class CoverageAndNoRepetitionTests {

        @Test
        @DisplayName("N invocazioni su N tracce → restituisce tutte le tracce senza duplicati")
        public void fullCycle_coversAllTracksWithoutRepetition() {
            // Arrange
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);

            // Act
            List<Track> played = drainCycle(queue);

            // Assert
            assertEquals(MULTI_QUEUE_SIZE, played.size(),
                    "Un ciclo completo deve produrre esattamente N tracce");
            assertTrue(played.containsAll(queue),
                    "Il ciclo deve coprire tutte le tracce della coda");
            assertEquals(MULTI_QUEUE_SIZE, new HashSet<>(played).size(),
                    "Nessuna traccia deve ripetersi all'interno dello stesso ciclo");
        }
    }

    // =========================================================================
    // T14.3.2 — Ordine non sequenziale
    // =========================================================================

    @Nested
    @DisplayName("Ordine non sequenziale")
    public class RandomOrderTests {

        @Test
        @DisplayName("la sequenza prodotta non coincide con l'ordine sequenziale originale")
        public void fullCycle_producesNonSequentialOrder() {
            // Arrange
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);

            // Act
            List<Track> played = drainCycle(queue);

            // Assert
            assertTrue(played.containsAll(queue),
                    "Pre-condizione: il ciclo deve comunque essere una permutazione completa");
            assertNotEquals(queue, played,
                    "Con seed fisso la modalità Shuffle deve riordinare le tracce, "
                            + "non riprodurle nell'ordine sequenziale originale");
        }
    }

    // =========================================================================
    // T14.3.3 — Fine del ciclo
    // =========================================================================

    @Nested
    @DisplayName("Fine del ciclo")
    public class EndOfCycleTests {

        @Test
        @DisplayName("all'(N+1)-esima invocazione → Optional.empty()")
        public void nextTrack_afterFullCycle_returnsEmpty() {
            // Arrange
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);
            int currentIndex = NO_TRACK_INDEX;

            // Act + Assert: le prime N invocazioni restituiscono una traccia...
            for (int i = 0; i < MULTI_QUEUE_SIZE; i++) {
                Optional<Track> result = strategy.nextTrack(queue, currentIndex);
                assertTrue(result.isPresent(),
                        "Le prime N invocazioni devono restituire una traccia (i=" + i + ")");
                currentIndex = queue.indexOf(result.get());
            }

            // ...la (N+1)-esima segnala la fine del ciclo.
            Optional<Track> overflow = strategy.nextTrack(queue, currentIndex);
            assertTrue(overflow.isEmpty(),
                    "Esaurite tutte le tracce del ciclo, l'invocazione successiva deve essere vuota");
        }
    }

    // =========================================================================
    // T14.3.4 — Boundary cases: coda vuota e singola traccia
    // =========================================================================

    @Nested
    @DisplayName("Boundary: coda vuota e singola traccia")
    public class BoundaryTests {

        @Test
        @DisplayName("coda vuota + NO_TRACK_INDEX → Optional.empty()")
        public void nextTrack_whenQueueEmpty_returnsEmpty() {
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

        @Test
        @DisplayName("singola traccia → restituisce la traccia, poi Optional.empty()")
        public void nextTrack_singleTrack_returnsTrackThenEmpty() {
            // Arrange
            List<Track> queue = mockQueueOf(SINGLE_QUEUE_SIZE);

            // Act
            Optional<Track> first = strategy.nextTrack(queue, NO_TRACK_INDEX);
            int currentIndex = first.map(queue::indexOf).orElse(NO_TRACK_INDEX);
            Optional<Track> second = strategy.nextTrack(queue, currentIndex);

            // Assert
            assertTrue(first.isPresent(), "L'unica traccia deve essere riprodotta");
            assertEquals(queue.get(FIRST_TRACK_INDEX), first.get(),
                    "Con una sola traccia la scelta casuale coincide con quella traccia");
            assertTrue(second.isEmpty(),
                    "Riprodotta l'unica traccia, il ciclo è terminato");
        }
    }

    // =========================================================================
    // T14.3.5 — Robustezza ed Explicit Reset
    // =========================================================================

    @Nested
    @DisplayName("Robustezza ed Explicit Reset")
    public class ResetAndRobustnessTests {

        @Test
        @DisplayName("reset() esaurito il ciclo → il ciclo riparta da capo (anche con currentIndex >= 0)")
        public void reset_afterExhaustedCycle_restartsCleanly() {
            // Arrange: esaurisce un primo ciclo completo
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);
            List<Track> firstCycle = drainCycle(queue);
            int lastIndex = queue.indexOf(firstCycle.get(firstCycle.size() - 1));

            // Act: reset esplicito e ripartenza con un indice NON NO_TRACK_INDEX,
            // a riprova che il restart non dipende dall'euristica sull'indice.
            strategy.reset();
            List<Track> secondCycle = drainCycle(queue, lastIndex);

            // Assert: il secondo ciclo è di nuovo completo e privo di ripetizioni
            assertEquals(MULTI_QUEUE_SIZE, secondCycle.size(),
                    "Dopo reset() il ciclo deve ripartire e coprire di nuovo tutte le tracce");
            assertTrue(secondCycle.containsAll(queue),
                    "Il ciclo rigenerato deve includere tutte le tracce della coda");
            assertEquals(MULTI_QUEUE_SIZE, new HashSet<>(secondCycle).size(),
                    "Anche il ciclo rigenerato non deve contenere ripetizioni");
        }

        @Test
        @DisplayName("reset() a metà ciclo → riavvia un ciclo completo")
        public void reset_midCycle_startsFreshCompleteCycle() {
            // Arrange: avvia un ciclo e consuma una sola traccia
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);
            Optional<Track> first = strategy.nextTrack(queue, NO_TRACK_INDEX);
            assertTrue(first.isPresent(), "Pre-condizione: il ciclo è avviato");
            int afterFirstIndex = queue.indexOf(first.get());

            // Act: reset a metà e ridrenaggio del nuovo ciclo
            strategy.reset();
            List<Track> restarted = drainCycle(queue, afterFirstIndex);

            // Assert
            assertEquals(MULTI_QUEUE_SIZE, restarted.size(),
                    "Dopo un reset a metà ciclo il nuovo ciclo deve coprire tutte le N tracce");
            assertTrue(restarted.containsAll(queue),
                    "Il nuovo ciclo deve essere una permutazione completa della coda");
        }

        @Test
        @DisplayName("reset() su strategia mai usata → non solleva eccezioni e il ciclo parte regolarmente")
        public void reset_onFreshStrategy_isSafe() {
            // Arrange
            List<Track> queue = mockQueueOf(MULTI_QUEUE_SIZE);

            // Act + Assert: reset idempotente sullo stato iniziale
            strategy.reset();
            List<Track> played = drainCycle(queue);
            assertEquals(MULTI_QUEUE_SIZE, played.size(),
                    "Un reset sullo stato iniziale non deve impedire l'avvio di un ciclo completo");
        }

        @Test
        @DisplayName("coda null → NullPointerException (contratto difensivo)")
        public void nextTrack_nullQueue_throwsNullPointerException() {
            // Act + Assert
            assertThrows(NullPointerException.class,
                    () -> strategy.nextTrack(null, NO_TRACK_INDEX),
                    "Il contratto difensivo deve rifiutare una coda null");
        }

        @Test
        @DisplayName("costruttore con Random null → NullPointerException")
        public void constructor_nullRandom_throwsNullPointerException() {
            // Act + Assert
            assertThrows(NullPointerException.class,
                    () -> new ShuffleStrategy(null),
                    "La sorgente di casualità non può essere null");
        }
    }
}

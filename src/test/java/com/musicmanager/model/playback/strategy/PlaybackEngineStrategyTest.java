package com.musicmanager.model.playback.strategy;

import com.musicmanager.model.playback.PlaybackEngine;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.musicmanager.model.entities.Track;

/**
 * Test suite per il ruolo di <em>Context</em> del pattern Strategy svolto da
 * {@link PlaybackEngine} (Task T13.1).
 *
 * <p>I test verificano in isolamento che il motore:
 * <ul>
 *   <li>accetti la {@link PlaybackStrategy} tramite constructor injection e
 *       setter injection, supportando il cambio dinamico a runtime;</li>
 *   <li>deleghi <strong>unicamente</strong> alla strategia iniettata il calcolo
 *       della traccia successiva, senza logica condizionale di modalità;</li>
 *   <li>gestisca in modo robusto il boundary case dell'assenza di strategia.</li>
 * </ul>
 *
 * <p>L'isolamento è ottenuto sia tramite mock Mockito sia tramite stub manuali
 * (classi anonime) della {@link PlaybackStrategy}, così da testare il Context
 * indipendentemente da qualunque strategia concreta (che sarà introdotta da
 * T13.2 in poi).</p>
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("PlaybackEngine — Strategy Context (T13.1)")
public class PlaybackEngineStrategyTest {

    private PlaybackEngine engine;

    @BeforeEach
    public void setUp() {
        engine = new PlaybackEngine();
    }

    /**
     * Crea una coda di tracce mock distinte (identità di riferimento), adatte a
     * verificare l'aggiornamento di posizione del Context.
     */
    private static List<Track> mockQueueOf(int size) {
        Track[] tracks = new Track[size];
        for (int i = 0; i < size; i++) {
            tracks[i] = mock(Track.class);
        }
        return List.of(tracks);
    }

    // =========================================================================
    // Dependency Injection della strategia
    // =========================================================================

    @Nested
    @DisplayName("Dependency Injection della strategia")
    public class DependencyInjectionTests {

        @Test
        @DisplayName("constructor injection: la strategia fornita è esposta da getStrategy()")
        public void constructorInjection_exposesStrategy() {
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);

            PlaybackEngine injected = new PlaybackEngine(strategy);

            assertSame(strategy, injected.getStrategy(),
                    "Il Context deve esporre la strategia iniettata via costruttore");
            assertTrue(injected.hasStrategy());
        }

        @Test
        @DisplayName("constructor injection con strategia null: NullPointerException")
        public void constructorInjection_nullStrategy_throwsNpe() {
            assertThrows(NullPointerException.class, () -> new PlaybackEngine(null),
                    "Il costruttore deve rifiutare una strategia null");
        }

        @Test
        @DisplayName("setter injection: la strategia impostata è esposta da getStrategy()")
        public void setterInjection_exposesStrategy() {
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);

            engine.setStrategy(strategy);

            assertSame(strategy, engine.getStrategy());
            assertTrue(engine.hasStrategy());
        }

        @Test
        @DisplayName("setter injection con strategia null: NullPointerException")
        public void setterInjection_nullStrategy_throwsNpe() {
            assertThrows(NullPointerException.class, () -> engine.setStrategy(null),
                    "Il setter deve rifiutare una strategia null");
        }

        @Test
        @DisplayName("hasStrategy(): false senza strategia, true dopo l'injection")
        public void hasStrategy_reflectsConfigurationState() {
            assertFalse(engine.hasStrategy(), "Un motore appena creato non ha strategia");

            engine.setStrategy(mock(PlaybackStrategy.class));

            assertTrue(engine.hasStrategy());
        }

        @Test
        @DisplayName("setStrategy() sostituisce la strategia corrente a runtime")
        public void setStrategy_replacesStrategyAtRuntime() {
            PlaybackStrategy first = mock(PlaybackStrategy.class);
            PlaybackStrategy second = mock(PlaybackStrategy.class);

            engine.setStrategy(first);
            engine.setStrategy(second);

            assertSame(second, engine.getStrategy(),
                    "L'ultima strategia iniettata deve sostituire la precedente");
        }
    }

    // =========================================================================
    // Delega della selezione alla strategia (playNext)
    // =========================================================================

    @Nested
    @DisplayName("Delega della selezione (playNext)")
    public class DelegationTests {

        @Test
        @DisplayName("playNext() delega la selezione alla strategia iniettata e riproduce la traccia ottenuta")
        public void playNext_delegatesSelectionToInjectedStrategy() {
            Track selected = mock(Track.class);
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.of(selected));
            engine.setStrategy(strategy);
            engine.loadQueue(List.of(selected));

            Optional<Track> result = engine.playNext();

            verify(strategy, times(1)).nextTrack(anyList(), anyInt());
            assertTrue(result.isPresent(), "playNext deve restituire la traccia scelta dalla strategia");
            assertSame(selected, result.get());
            assertSame(selected, engine.getCurrentTrack(), "La traccia corrente deve essere quella scelta");
            verify(selected, times(1)).play();
        }

        @Test
        @DisplayName("playNext() passa alla strategia la coda corrente e la posizione (inizialmente NO_TRACK_INDEX)")
        public void playNext_passesCurrentQueueAndPositionToStrategy() {
            List<Track> tracks = mockQueueOf(3);
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.of(tracks.get(0)));
            engine.setStrategy(strategy);
            engine.loadQueue(tracks);

            engine.playNext();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<Track>> queueCaptor = ArgumentCaptor.forClass(List.class);
            verify(strategy).nextTrack(queueCaptor.capture(), eq(PlaybackEngine.NO_TRACK_INDEX));
            assertEquals(tracks, queueCaptor.getValue(),
                    "La strategia deve ricevere la coda corrente del Context");
        }

        @Test
        @DisplayName("playNext() aggiorna traccia e indice correnti in base al risultato della strategia")
        public void playNext_updatesCurrentStateFromStrategyResult() {
            List<Track> tracks = mockQueueOf(3);
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.of(tracks.get(1)));
            engine.setStrategy(strategy);
            engine.loadQueue(tracks);

            engine.playNext();

            assertSame(tracks.get(1), engine.getCurrentTrack());
            assertEquals(1, engine.getCurrentIndex(),
                    "L'indice corrente deve riflettere la posizione della traccia scelta");
        }

        @Test
        @DisplayName("playNext() rialimenta la strategia con la posizione aggiornata a ogni chiamata")
        public void playNext_feedsBackUpdatedPositionAcrossCalls() {
            List<Track> tracks = mockQueueOf(3);
            // Stub manuale che imita una progressione sequenziale: dipende
            // esclusivamente dall'indice corrente fornito dal Context.
            PlaybackStrategy sequentialLikeStub = (queue, currentIndex) -> {
                int next = currentIndex + 1;
                return next < queue.size() ? Optional.of(queue.get(next)) : Optional.empty();
            };
            engine.setStrategy(sequentialLikeStub);
            engine.loadQueue(tracks);

            engine.playNext();
            assertEquals(0, engine.getCurrentIndex(), "Prima chiamata: dovrebbe partire dall'indice 0");

            engine.playNext();
            assertEquals(1, engine.getCurrentIndex(), "Seconda chiamata: il Context rialimenta l'indice aggiornato");

            assertSame(tracks.get(1), engine.getCurrentTrack());
        }

        @Test
        @DisplayName("playNext() a fine coda (Optional vuoto): nessuna riproduzione, stato invariato")
        public void playNext_endOfQueue_leavesStateUnchanged() {
            List<Track> tracks = mockQueueOf(2);
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.empty());
            engine.setStrategy(strategy);
            engine.loadQueue(tracks);

            Optional<Track> result = engine.playNext();

            assertTrue(result.isEmpty(), "A fine coda playNext deve restituire Optional vuoto");
            assertNull(engine.getCurrentTrack(), "Nessuna traccia deve diventare corrente");
            assertEquals(PlaybackEngine.NO_TRACK_INDEX, engine.getCurrentIndex(), "La posizione deve restare invariata");
            tracks.forEach(track -> verifyNoInteractions(track));
        }

        @Test
        @DisplayName("il cambio di strategia a runtime ridirige la delega su quella nuova")
        public void runtimeSwap_redirectsDelegationToNewStrategy() {
            PlaybackStrategy first = mock(PlaybackStrategy.class);
            PlaybackStrategy second = mock(PlaybackStrategy.class);
            when(first.nextTrack(anyList(), anyInt())).thenReturn(Optional.empty());
            when(second.nextTrack(anyList(), anyInt())).thenReturn(Optional.empty());
            engine.loadQueue(mockQueueOf(2));

            engine.setStrategy(first);
            engine.playNext();

            engine.setStrategy(second);
            engine.playNext();

            verify(first, times(1)).nextTrack(anyList(), anyInt());
            verify(second, times(1)).nextTrack(anyList(), anyInt());
        }
    }

    // =========================================================================
    // Boundary case: assenza di strategia
    // =========================================================================

    @Nested
    @DisplayName("Boundary case: assenza di strategia")
    public class MissingStrategyTests {

        @Test
        @DisplayName("playNext() senza strategia iniettata: IllegalStateException (fail-fast)")
        public void playNext_withoutStrategy_throwsIllegalState() {
            engine.loadQueue(mockQueueOf(2));

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> engine.playNext(),
                    "Senza strategia il Context non può determinare la traccia successiva");
            assertNotNull(ex.getMessage());
        }

        @Test
        @DisplayName("playNext() non lancia più dopo l'injection di una strategia valida")
        public void playNext_afterStrategyInjection_doesNotThrow() {
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.empty());
            engine.loadQueue(mockQueueOf(2));
            engine.setStrategy(strategy);

            assertDoesNotThrow(() -> engine.playNext());
        }
    }

    // =========================================================================
    // Isolamento con stub manuale (classe anonima), senza framework di mocking
    // =========================================================================

    @Nested
    @DisplayName("Isolamento con stub manuale (classe anonima)")
    public class AnonymousStubTests {

        @Test
        @DisplayName("il Context invoca lo stub iniettato e riproduce la traccia da esso restituita")
        public void playNext_withAnonymousStub_invokesStrategyAndPlaysResult() {
            List<Track> tracks = mockQueueOf(3);
            AtomicInteger invocationCount = new AtomicInteger();

            // Stub manuale della Strategy: conta le invocazioni e restituisce
            // sempre la prima traccia della coda. Dimostra che il Context delega
            // alla strategia iniettata, indipendentemente da Mockito.
            PlaybackStrategy countingStub = new PlaybackStrategy() {
                @Override
                public Optional<Track> nextTrack(List<Track> queue, int currentIndex) {
                    invocationCount.incrementAndGet();
                    return queue.isEmpty() ? Optional.empty() : Optional.of(queue.get(0));
                }
            };
            engine.setStrategy(countingStub);
            engine.loadQueue(tracks);

            Optional<Track> result = engine.playNext();

            assertEquals(1, invocationCount.get(), "Il Context deve invocare la strategia esattamente una volta");
            assertTrue(result.isPresent());
            assertSame(tracks.get(0), result.get());
            assertSame(tracks.get(0), engine.getCurrentTrack());
            verify(tracks.get(0), times(1)).play();
        }
    }

    // =========================================================================
    // Gestione della coda di riproduzione
    // =========================================================================

    @Nested
    @DisplayName("Gestione della coda di riproduzione")
    public class QueueManagementTests {

        @Test
        @DisplayName("loadQueue(null) lancia NullPointerException")
        public void loadQueue_null_throwsNpe() {
            assertThrows(NullPointerException.class, () -> engine.loadQueue(null));
        }

        @Test
        @DisplayName("getQueue() restituisce una copia non modificabile")
        public void getQueue_returnsUnmodifiableCopy() {
            engine.loadQueue(mockQueueOf(2));

            List<Track> exposed = engine.getQueue();

            assertEquals(2, exposed.size());
            assertThrows(UnsupportedOperationException.class, () -> exposed.add(mock(Track.class)));
        }

        @Test
        @DisplayName("loadQueue() ripristina la posizione corrente")
        public void loadQueue_resetsCurrentPosition() {
            PlaybackStrategy strategy = mock(PlaybackStrategy.class);
            List<Track> tracks = mockQueueOf(2);
            when(strategy.nextTrack(anyList(), anyInt())).thenReturn(Optional.of(tracks.get(0)));
            engine.setStrategy(strategy);
            engine.loadQueue(tracks);
            engine.playNext();

            engine.loadQueue(mockQueueOf(3));

            assertEquals(PlaybackEngine.NO_TRACK_INDEX, engine.getCurrentIndex());
            assertNull(engine.getCurrentTrack());
        }
    }
}

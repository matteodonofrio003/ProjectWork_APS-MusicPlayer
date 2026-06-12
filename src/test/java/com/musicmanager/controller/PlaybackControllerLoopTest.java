package com.musicmanager.controller;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.playback.strategy.LoopMode;
import com.musicmanager.model.playback.strategy.LoopStrategy;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.PlaybackMode;
import com.musicmanager.model.playback.strategy.SequentialStrategy;
import com.musicmanager.model.playback.strategy.ShuffleStrategy;
import com.musicmanager.model.playback.state.PlaybackContext;
import com.musicmanager.view.PlaybackView;

/**
 * Test suite per il wiring MVC e il ciclo di stato della modalità Loop gestiti
 * dal {@link PlaybackController} (Task T15.3, Scenario 4 — State Cycle).
 *
 * <p><strong>Isolamento dalla View:</strong> non viene istanziata alcuna classe
 * del package {@code view}. Al suo posto si usa {@link FakePlaybackView}, un
 * test double scritto a mano che implementa l'astrazione {@link PlaybackView}
 * (Dependency Inversion). Il double svolge un doppio ruolo, lo stesso del View
 * reale:</p>
 * <ul>
 *   <li><em>sorgente di input</em>: cattura i {@link Runnable} registrati dal
 *       Controller, così che i test possano simulare i click dell'utente;</li>
 *   <li><em>Observer</em>: poiché {@code PlaybackView} estende
 *       {@code PlaybackListener}, il Controller lo registra sul motore; il double
 *       registra le notifiche {@code onPlaybackModeChanged} ricevute in tempo
 *       reale dal Model.</li>
 * </ul>
 *
 * <p>Nessun framework di mocking: si sfrutta il design pulito basato su
 * interfacce. Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 *
 * @see PlaybackController
 * @see PlaybackEngine
 * @see PlaybackMode
 */
@DisplayName("PlaybackController — ciclo di stato Loop e wiring Observer (T15.3)")
public class PlaybackControllerLoopTest {

    private PlaybackEngine engine;
    private PlaybackContext context;
    private FakePlaybackView view;

    @BeforeEach
    public void setUp() {
        // DRY: il Controller, costruendosi, aggancia gli handler della View e la
        // registra come Observer del motore. Lo si crea per i suoi effetti di
        // wiring: il resto del test interagisce tramite la View e il motore.
        engine = new PlaybackEngine();
        context = new PlaybackContext();
        view = new FakePlaybackView();
        new PlaybackController(engine, view, context);
    }

    // =========================================================================
    // Test double della View (nessuna classe del package view)
    // =========================================================================

    /**
     * Doppio di test di {@link PlaybackView}: cattura le callback registrate dal
     * Controller (per simulare i click) e registra le notifiche di modalità
     * ricevute come Observer del Model.
     */
    private static final class FakePlaybackView implements PlaybackView {

        private Runnable sequentialAction;
        private Runnable shuffleAction;
        private Runnable loopAction;
        private final List<PlaybackMode> notifiedModes = new ArrayList<>();

        @Override
        public void addSequentialModeListener(Runnable action) {
            this.sequentialAction = action;
        }

        @Override
        public void addShuffleModeListener(Runnable action) {
            this.shuffleAction = action;
        }

        @Override
        public void addLoopModeListener(Runnable action) {
            this.loopAction = action;
        }

        @Override
        public void onPlaybackModeChanged(PlaybackMode mode) {
            // Ruolo Observer: registra (senza alcuna logica) ciò che il Model spinge.
            notifiedModes.add(mode);
        }

        void clickSequential() {
            sequentialAction.run();
        }

        void clickShuffle() {
            shuffleAction.run();
        }

        void clickLoop() {
            loopAction.run();
        }

        List<PlaybackMode> notifiedModes() {
            return notifiedModes;
        }
    }

    // =========================================================================
    // Scenario 4 — Transizione tra modalità (State Cycle)
    // =========================================================================

    @Nested
    @DisplayName("Scenario 4 — Ciclo di stato del toggle Loop (Observer end-to-end)")
    public class LoopToggleCycleTests {

        /**
         * Verifica end-to-end il ciclo richiesto dalla User Story: partendo da
         * Sequenziale, ogni attivazione del toggle Loop avanza lo stato
         * (Loop coda → Loop traccia → ritorno a Sequenziale) e la View, in quanto
         * Observer, riceve in tempo reale ogni transizione con il parametro corretto.
         */
        @Test
        @DisplayName("Sequenziale → Loop coda → Sequenziale, notificato in tempo reale")
        public void loopToggle_cyclesThroughModes_notifyingViewInRealTime() {
            // Arrange: si parte dalla modalità Sequenziale
            view.clickSequential();

            // Act: due attivazioni successive del toggle Loop
            view.clickLoop(); // → Loop intera coda
            view.clickLoop(); // → ritorno a Sequenziale

            // Assert: l'Observer ha ricevuto, in ordine, ogni transizione
            assertIterableEquals(
                    List.of(PlaybackMode.SEQUENTIAL,
                            PlaybackMode.LOOP_ENTIRE_QUEUE,
                            PlaybackMode.SEQUENTIAL),
                    view.notifiedModes(),
                    "La View deve essere notificata in real-time di ogni cambio di modalità");
            assertEquals(PlaybackMode.SEQUENTIAL, engine.getCurrentMode(),
                    "Il Model resta la single source of truth della modalità corrente");
        }

        @Test
        @DisplayName("primo toggle dallo stato iniziale (nessuna modalità) → entra in Loop coda")
        public void firstLoopToggle_fromInitialState_entersEntireQueue() {
            // Act
            view.clickLoop();

            // Assert
            assertIterableEquals(List.of(PlaybackMode.LOOP_ENTIRE_QUEUE), view.notifiedModes());
            assertEquals(PlaybackMode.LOOP_ENTIRE_QUEUE, engine.getCurrentMode());
        }

        @Test
        @DisplayName("ogni attivazione del toggle produce esattamente una notifica")
        public void eachToggle_producesExactlyOneNotification() {
            // Act
            view.clickLoop();
            view.clickLoop();

            // Assert
            assertEquals(2, view.notifiedModes().size(),
                    "Ogni click sul toggle deve generare una sola notifica di modalità");
        }
    }

    // =========================================================================
    // Iniezione della strategia concreta corretta per ogni modalità
    // =========================================================================

    @Nested
    @DisplayName("Iniezione della strategia concreta per modalità")
    public class StrategyInjectionTests {

        @Test
        @DisplayName("Loop coda → inietta una LoopStrategy in modalità ENTIRE_QUEUE")
        public void loopQueue_injectsLoopStrategyEntireQueue() {
            // Act
            view.clickLoop();

            // Assert
            LoopStrategy strategy = assertInstanceOf(LoopStrategy.class, engine.getStrategy(),
                    "Il Controller deve iniettare una LoopStrategy nel motore");
            assertEquals(LoopMode.ENTIRE_QUEUE, strategy.getLoopMode());
        }

        @Test
        @DisplayName("Loop singola traccia → inietta una LoopStrategy in modalità SINGLE_TRACK (azione diretta)")
        public void loopSingleTrack_injectsLoopStrategySingleTrack() {
            // Act: l'azione non parte dal main toggle, ma dalla colonna Azioni
            PlaybackController controller = new PlaybackController(engine, view, context);
            com.musicmanager.model.entities.Track dummyTrack = new com.musicmanager.model.entities.Track() {
                @Override public String getTitle() { return "Title"; }
                @Override public String getAuthor() { return "Author"; }
                @Override public int getDuration() { return 100; }
                @Override public String getGenre() { return "Genre"; }
                @Override public int getYear() { return 2023; }
                @Override public void play() {}
                @Override public void updateMetadata(String title, String author, int duration, String genre, int year) {}
                // Stub minimali del contratto VisualTag (US-20): non rilevanti per questo test.
                @Override public java.util.Set<com.musicmanager.model.entities.VisualTag> getTags() { return java.util.Collections.emptySet(); }
                @Override public boolean addTag(com.musicmanager.model.entities.VisualTag tag) { return false; }
                @Override public boolean removeTag(com.musicmanager.model.entities.VisualTag tag) { return false; }
                // Stub del contratto playCount (Luigi2): non rilevante per questo test.
                @Override public int getPlayCount() { return 0; }
                @Override public void incrementPlayCount() {}
            };
            controller.handleLoopSingleTrack(dummyTrack);

            // Assert
            LoopStrategy strategy = assertInstanceOf(LoopStrategy.class, engine.getStrategy());
            assertEquals(LoopMode.SINGLE_TRACK, strategy.getLoopMode());
        }

        @Test
        @DisplayName("ritorno a Sequenziale (dal loop coda) → inietta una SequentialStrategy")
        public void backToSequential_injectsSequentialStrategy() {
            // Act: ciclo completo del toggle (2 click)
            view.clickLoop(); // Entra in LOOP_ENTIRE_QUEUE
            view.clickLoop(); // Torna a SEQUENTIAL

            // Assert
            assertInstanceOf(SequentialStrategy.class, engine.getStrategy());
        }

        @Test
        @DisplayName("selezione Shuffle → inietta una ShuffleStrategy e notifica SHUFFLE")
        public void shuffle_injectsShuffleStrategy() {
            // Act
            view.clickShuffle();

            // Assert
            assertInstanceOf(ShuffleStrategy.class, engine.getStrategy());
            assertEquals(PlaybackMode.SHUFFLE, engine.getCurrentMode());
        }
    }

    // =========================================================================
    // Contratto del costruttore
    // =========================================================================

    @Nested
    @DisplayName("Contratto del costruttore")
    public class ConstructorTests {

        @Test
        @DisplayName("dipendenze null → NullPointerException")
        public void nullDependencies_throwNpe() {
            PlaybackEngine e = new PlaybackEngine();
            PlaybackContext c = new PlaybackContext();
            FakePlaybackView v = new FakePlaybackView();

            assertThrows(NullPointerException.class, () -> new PlaybackController(null, v, c));
            assertThrows(NullPointerException.class, () -> new PlaybackController(e, null, c));
            assertThrows(NullPointerException.class, () -> new PlaybackController(e, v, null));
        }
    }
}

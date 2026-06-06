package com.musicmanager.model.playback;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.playback.strategy.PlaybackStrategy;

/**
 * Test suite per il ruolo di <em>Subject</em> del pattern Observer svolto da
 * {@link PlaybackEngine} riguardo ai cambi di {@link PlaybackMode} (Task T15.3,
 * US-15).
 *
 * <p>Verifica in <strong>totale isolamento dalla View</strong> che il Model
 * notifichi correttamente gli Observer registrati. Coerentemente con i vincoli
 * di testing, <strong>non si usa Mockito</strong>: si sfrutta il design pulito
 * basato su interfacce (Dependency Inversion) iniettando uno
 * <em>spy</em> scritto a mano ({@link RecordingPlaybackListener}) che intercetta
 * e registra le notifiche, e si riusano direttamente le strategie reali del
 * Model come dipendenze.</p>
 *
 * <p>Ogni test segue il pattern Arrange–Act–Assert (AAA).</p>
 *
 * @see PlaybackEngine
 * @see PlaybackListener
 * @see PlaybackMode
 */
@DisplayName("PlaybackEngine — Subject Observer della modalità (T15.3)")
public class PlaybackEngineObserverTest {

    private PlaybackEngine engine;
    private RecordingPlaybackListener listener;

    @BeforeEach
    public void setUp() {
        // DRY: motore e spy ricreati prima di ogni test (stato pulito).
        engine = new PlaybackEngine();
        listener = new RecordingPlaybackListener();
    }

    // =========================================================================
    // Spy manuale dell'Observer (nessun framework di mocking)
    // =========================================================================

    /**
     * Spy scritto a mano del contratto {@link PlaybackListener}: registra in
     * ordine tutte le modalità ricevute, permettendo di asserire numero, ordine
     * e valore delle notifiche emesse dal Subject senza ricorrere a Mockito.
     */
    private static final class RecordingPlaybackListener implements PlaybackListener {

        private final List<PlaybackMode> received = new ArrayList<>();

        @Override
        public void onPlaybackModeChanged(PlaybackMode mode) {
            received.add(mode);
        }

        List<PlaybackMode> received() {
            return received;
        }

        int notifications() {
            return received.size();
        }
    }

    /**
     * Strategia fittizia minimale: i test della notifica non dipendono dalla
     * logica di selezione della traccia, quindi basta un contratto valido.
     */
    private static PlaybackStrategy anyStrategy() {
        return (List<Track> queue, int currentIndex) -> Optional.empty();
    }

    // =========================================================================
    // Notifica del cambio di modalità
    // =========================================================================

    @Nested
    @DisplayName("Notifica del cambio di modalità")
    public class NotificationTests {

        @Test
        @DisplayName("setStrategy(strategy, mode) notifica l'Observer con la modalità esatta")
        public void modeAwareSetStrategy_notifiesListenerWithMode() {
            // Arrange
            engine.addPlaybackListener(listener);

            // Act
            engine.setStrategy(anyStrategy(), PlaybackMode.LOOP_ENTIRE_QUEUE);

            // Assert
            assertEquals(1, listener.notifications(), "Un cambio di modalità deve produrre esattamente una notifica");
            assertEquals(PlaybackMode.LOOP_ENTIRE_QUEUE, listener.received().get(0),
                    "L'Observer deve ricevere la modalità applicata");
            assertEquals(PlaybackMode.LOOP_ENTIRE_QUEUE, engine.getCurrentMode(),
                    "Il motore deve aggiornare la modalità corrente (single source of truth)");
        }

        @Test
        @DisplayName("cambi multipli → notifiche in ordine; getCurrentMode riflette l'ultima")
        public void multipleChanges_areDeliveredInOrder() {
            // Arrange
            engine.addPlaybackListener(listener);

            // Act
            engine.setStrategy(anyStrategy(), PlaybackMode.SEQUENTIAL);
            engine.setStrategy(anyStrategy(), PlaybackMode.SHUFFLE);
            engine.setStrategy(anyStrategy(), PlaybackMode.LOOP_SINGLE_TRACK);

            // Assert
            assertIterableEquals(
                    List.of(PlaybackMode.SEQUENTIAL, PlaybackMode.SHUFFLE, PlaybackMode.LOOP_SINGLE_TRACK),
                    listener.received(),
                    "Le notifiche devono arrivare nell'ordine dei cambi di modalità");
            assertEquals(PlaybackMode.LOOP_SINGLE_TRACK, engine.getCurrentMode());
        }

        @Test
        @DisplayName("tutti gli Observer registrati ricevono la notifica (broadcast)")
        public void allRegisteredListeners_areNotified() {
            // Arrange
            RecordingPlaybackListener second = new RecordingPlaybackListener();
            engine.addPlaybackListener(listener);
            engine.addPlaybackListener(second);

            // Act
            engine.setStrategy(anyStrategy(), PlaybackMode.SHUFFLE);

            // Assert
            assertEquals(PlaybackMode.SHUFFLE, listener.received().get(0));
            assertEquals(PlaybackMode.SHUFFLE, second.received().get(0));
        }

        @Test
        @DisplayName("setStrategy(strategy) senza modalità non notifica (iniezione grezza)")
        public void rawSetStrategy_doesNotNotify() {
            // Arrange
            engine.addPlaybackListener(listener);

            // Act
            engine.setStrategy(anyStrategy());

            // Assert
            assertEquals(0, listener.notifications(),
                    "Il setter a singolo argomento è iniezione grezza: non deve emettere notifiche di modalità");
            assertNull(engine.getCurrentMode(),
                    "Senza il setter mode-aware la modalità corrente resta non impostata");
        }
    }

    // =========================================================================
    // Registrazione e de-registrazione degli Observer
    // =========================================================================

    @Nested
    @DisplayName("Registrazione e de-registrazione degli Observer")
    public class RegistrationTests {

        @Test
        @DisplayName("getCurrentMode() è null finché non viene applicata una modalità")
        public void currentMode_initiallyNull() {
            assertNull(engine.getCurrentMode(), "Un motore appena creato non ha ancora una modalità");
        }

        @Test
        @DisplayName("registrazione idempotente: lo stesso Observer non riceve notifiche duplicate")
        public void addPlaybackListener_isIdempotent() {
            // Arrange
            engine.addPlaybackListener(listener);
            engine.addPlaybackListener(listener);

            // Act
            engine.setStrategy(anyStrategy(), PlaybackMode.SEQUENTIAL);

            // Assert
            assertEquals(1, listener.notifications(),
                    "Una doppia registrazione dello stesso Observer non deve duplicare le notifiche");
        }

        @Test
        @DisplayName("removePlaybackListener: l'Observer rimosso non riceve più notifiche")
        public void removedListener_isNoLongerNotified() {
            // Arrange
            engine.addPlaybackListener(listener);
            engine.removePlaybackListener(listener);

            // Act
            engine.setStrategy(anyStrategy(), PlaybackMode.SEQUENTIAL);

            // Assert
            assertEquals(0, listener.notifications(), "Un Observer de-registrato non deve più essere notificato");
        }

        @Test
        @DisplayName("addPlaybackListener(null) / removePlaybackListener(null) → NullPointerException")
        public void nullListener_throwsNpe() {
            assertThrows(NullPointerException.class, () -> engine.addPlaybackListener(null));
            assertThrows(NullPointerException.class, () -> engine.removePlaybackListener(null));
        }
    }

    // =========================================================================
    // Contratto difensivo del setter mode-aware
    // =========================================================================

    @Nested
    @DisplayName("Contratto difensivo del setter mode-aware")
    public class DefensiveContractTests {

        @Test
        @DisplayName("setStrategy(strategy, null) → NullPointerException e nessuna notifica")
        public void nullMode_throwsNpeAndDoesNotNotify() {
            // Arrange
            engine.addPlaybackListener(listener);

            // Act + Assert
            assertThrows(NullPointerException.class, () -> engine.setStrategy(anyStrategy(), null));
            assertEquals(0, listener.notifications(), "Una modalità null non deve generare alcuna notifica");
        }

        @Test
        @DisplayName("setStrategy(null, mode) → NullPointerException")
        public void nullStrategy_throwsNpe() {
            assertThrows(NullPointerException.class, () -> engine.setStrategy(null, PlaybackMode.SEQUENTIAL));
        }
    }
}

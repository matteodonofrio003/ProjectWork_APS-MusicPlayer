package com.musicmanager.model.playback.state;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.ProxyTrack;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;

/**
 * Test del pattern State per la gestione della riproduzione.
 *
 * <p>Verifica le transizioni di stato, le operazioni non consentite,
 * il caricamento di tracce/playlist, il thread di riproduzione non bloccante,
 * il salvataggio del secondo corrente alla pausa e la notifica
 * degli observer in tempo reale.</p>
 */
class PlaybackStateTest {

    private PlaybackContext context;
    private Track sampleTrack;
    private Track sampleTrack2;
    private Track sampleTrack3;

    @BeforeEach
    @SuppressWarnings("unused")
    void setUp() {
        context = new PlaybackContext();
        sampleTrack = new ProxyTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975, null);
        sampleTrack2 = new ProxyTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982, null);
        sampleTrack3 = new ProxyTrack("Imagine", "John Lennon", 183, "Soft Rock", 1971, null);
    }

    // =========================================================================
    // Stato iniziale
    // =========================================================================

    @Nested
    @DisplayName("Stato iniziale del contesto")
    @SuppressWarnings("unused")
    class StatoIniziale {

        @Test
        @DisplayName("Lo stato iniziale deve essere PausedState")
        void statoIniziale_DevEsserePaused() {
            assertInstanceOf(PausedState.class, context.getState());
        }

        @Test
        @DisplayName("Nessuna traccia caricata inizialmente")
        void nessunaTraccaCaricataInizialmente() {
            assertNull(context.getCurrentTrack());
            assertEquals(-1, context.getCurrentTrackIndex());
            assertTrue(context.getTracks().isEmpty());
        }

        @Test
        @DisplayName("Il secondo corrente iniziale è 0")
        void secondoCorrenteIniziale_Zero() {
            assertEquals(0, context.getCurrentSecond());
        }
    }

    // =========================================================================
    // Transizioni da PausedState
    // =========================================================================

    @Nested
    @DisplayName("Transizioni da PausedState")
    @SuppressWarnings("unused")
    class TransizioniDaPaused {

        @Test
        @DisplayName("play() da PausedState → PlayingState")
        void play_DaPaused_TransizioneAPlaying() {
            context.loadTrack(sampleTrack);
            assertInstanceOf(PausedState.class, context.getState());

            context.play();

            assertInstanceOf(PlayingState.class, context.getState());

            // Cleanup
            context.pause();
        }

        @Test
        @DisplayName("pause() da PausedState → IllegalStateException")
        void pause_DaPaused_LanciaEccezione() {
            context.loadTrack(sampleTrack);

            assertThrows(IllegalStateException.class, () -> context.pause());
        }

        @Test
        @DisplayName("play() senza traccia caricata → IllegalStateException")
        void play_SenzaTraccia_LanciaEccezione() {
            assertThrows(IllegalStateException.class, () -> context.play());
        }

        @Test
        @DisplayName("pause() senza traccia caricata → IllegalStateException")
        void pause_SenzaTraccia_LanciaEccezione() {
            assertThrows(IllegalStateException.class, () -> context.pause());
        }
    }

    // =========================================================================
    // Transizioni da PlayingState
    // =========================================================================

    @Nested
    @DisplayName("Transizioni da PlayingState")
    @SuppressWarnings("unused")
    class TransizioniDaPlaying {

        @BeforeEach
        void portaInPlaying() {
            context.loadTrack(sampleTrack);
            context.play();
        }

        @Test
        @DisplayName("pause() da PlayingState → PausedState")
        void pause_DaPlaying_TransizioneAPaused() {
            assertInstanceOf(PlayingState.class, context.getState());

            context.pause();

            assertInstanceOf(PausedState.class, context.getState());
        }

        @Test
        @DisplayName("play() da PlayingState → IllegalStateException")
        void play_DaPlaying_LanciaEccezione() {
            assertThrows(IllegalStateException.class, () -> context.play());
            // Cleanup
            context.pause();
        }
    }

    // =========================================================================
    // Ciclo completo play → pause → play
    // =========================================================================

    @Nested
    @DisplayName("Ciclo completo di transizioni")
    class CicloCompleto {

        @Test
        @DisplayName("play → pause → play: ciclo completo valido")
        void cicloCompletoPlayPausePlay() {
            context.loadTrack(sampleTrack);

            assertInstanceOf(PausedState.class, context.getState());

            context.play();
            assertInstanceOf(PlayingState.class, context.getState());

            context.pause();
            assertInstanceOf(PausedState.class, context.getState());

            context.play();
            assertInstanceOf(PlayingState.class, context.getState());

            // Cleanup
            context.pause();
        }
    }

    // =========================================================================
    // Thread di riproduzione e secondo corrente
    // =========================================================================

    @Nested
    @DisplayName("Thread di riproduzione e secondo corrente")
    class ThreadRiproduzione {

        @Test
        @DisplayName("Il secondo corrente parte da 0 dopo loadTrack")
        void secondoCorrente_ParteAZero() {
            context.loadTrack(sampleTrack);
            assertEquals(0, context.getCurrentSecond());
        }

        @Test
        @DisplayName("Il secondo corrente incrementa durante la riproduzione")
        void secondoCorrente_IncrementaDuranteRiproduzione() throws InterruptedException {
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(2500);

            context.pause();
            int secondoSalvato = context.getCurrentSecond();
            assertTrue(secondoSalvato >= 2,
                    "Il secondo corrente dovrebbe essere >= 2 dopo ~2.5s, ma è: " + secondoSalvato);
        }

        @Test
        @DisplayName("Il secondo corrente è preservato alla pausa")
        void secondoCorrente_PreservatoAllaPausa() throws InterruptedException {
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(2500);

            context.pause();
            int secondoAlPause = context.getCurrentSecond();
            assertTrue(secondoAlPause >= 2,
                    "Il secondo alla pausa dovrebbe essere >= 2, ma è: " + secondoAlPause);

            Thread.sleep(1500);
            assertEquals(secondoAlPause, context.getCurrentSecond(),
                    "Il secondo non deve incrementare durante la pausa");
        }

        @Test
        @DisplayName("La ripresa continua dal secondo salvato")
        void ripresa_ContinuaDalSecondoSalvato() throws InterruptedException {
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(2500);

            context.pause();
            int secondoAlPause = context.getCurrentSecond();

            context.play();
            Thread.sleep(1500);

            context.pause();
            int secondoDopo = context.getCurrentSecond();
            assertTrue(secondoDopo > secondoAlPause,
                    "Il secondo dopo la ripresa (" + secondoDopo +
                    ") dovrebbe essere maggiore del secondo alla pausa (" + secondoAlPause + ")");
        }

        @Test
        @DisplayName("loadTrack resetta il secondo corrente a 0")
        void loadTrack_ResettaSecondo() throws InterruptedException {
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(2500);

            context.loadTrack(sampleTrack2);
            assertEquals(0, context.getCurrentSecond(),
                    "Il secondo deve essere 0 dopo loadTrack");
            assertInstanceOf(PausedState.class, context.getState());
        }

        @Test
        @DisplayName("Il thread di riproduzione è non bloccante")
        void thread_NonBloccante() {
            context.loadTrack(sampleTrack);

            long startTime = System.currentTimeMillis();
            context.play();
            long elapsed = System.currentTimeMillis() - startTime;

            assertTrue(elapsed < 100,
                    "play() deve essere non bloccante, ma ha impiegato " + elapsed + "ms");

            // Cleanup
            context.pause();
        }
    }

    // =========================================================================
    // Pattern Observer
    // =========================================================================

    @Nested
    @DisplayName("Pattern Observer — notifica degli observer")
    class PatternObserver {

        /** Observer di test che registra tutte le notifiche ricevute. */
        private final CopyOnWriteArrayList<int[]> notifiche = new CopyOnWriteArrayList<>();
        private final List<Track> tracceNotificate = new CopyOnWriteArrayList<>();

        private final PlaybackObserver testObserver = (track, time) -> {
            tracceNotificate.add(track);
            notifiche.add(new int[]{time});
        };

        @Test
        @DisplayName("L'observer riceve notifiche durante la riproduzione")
        void observer_RiceveNotificheDuranteRiproduzione() throws InterruptedException {
            context.addObserver(testObserver);
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(3500);

            context.pause();

            // Deve aver ricevuto almeno 3 notifiche di avanzamento (1s, 2s, 3s)
            // più la notifica iniziale di play e quella di pause
            assertTrue(notifiche.size() >= 3,
                    "L'observer dovrebbe ricevere almeno 3 notifiche, ma ne ha ricevute: " + notifiche.size());
        }

        @Test
        @DisplayName("L'observer riceve la traccia corrente nelle notifiche")
        void observer_RiceveTraccaCorretta() throws InterruptedException {
            context.addObserver(testObserver);
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(1500);

            context.pause();

            assertFalse(tracceNotificate.isEmpty(), "L'observer dovrebbe ricevere almeno una notifica");
            for (Track t : tracceNotificate) {
                assertEquals(sampleTrack, t,
                        "La traccia notificata dovrebbe essere quella caricata");
            }
        }

        @Test
        @DisplayName("L'observer riceve secondi crescenti durante la riproduzione")
        void observer_RiceveSecondiCrescenti() throws InterruptedException {
            context.addObserver(testObserver);
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(3500);

            context.pause();

            // Verifica che almeno alcune notifiche abbiano secondi crescenti
            boolean haSecondiCrescenti = false;
            for (int i = 1; i < notifiche.size(); i++) {
                if (notifiche.get(i)[0] > notifiche.get(i - 1)[0]) {
                    haSecondiCrescenti = true;
                    break;
                }
            }
            assertTrue(haSecondiCrescenti,
                    "Le notifiche dovrebbero contenere secondi crescenti");
        }

        @Test
        @DisplayName("L'observer rimosso non riceve più notifiche")
        void observer_Rimosso_NonRiceveNotifiche() throws InterruptedException {
            context.addObserver(testObserver);
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(1500);

            context.pause();
            int notifichePrimaRimozione = notifiche.size();

            // Rimuove l'observer
            context.removeObserver(testObserver);

            context.play();
            Thread.sleep(1500);
            context.pause();

            assertEquals(notifichePrimaRimozione, notifiche.size(),
                    "L'observer rimosso non deve ricevere ulteriori notifiche");
        }

        @Test
        @DisplayName("Più observer ricevono tutti le notifiche")
        void piuObserver_RicevonoTuttiNotifiche() throws InterruptedException {
            List<Integer> notificheObserver2 = new CopyOnWriteArrayList<>();
            PlaybackObserver secondoObserver = (track, time) -> notificheObserver2.add(time);

            context.addObserver(testObserver);
            context.addObserver(secondoObserver);
            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(2500);

            context.pause();

            assertTrue(notifiche.size() >= 2,
                    "Il primo observer dovrebbe ricevere almeno 2 notifiche");
            assertTrue(notificheObserver2.size() >= 2,
                    "Il secondo observer dovrebbe ricevere almeno 2 notifiche");
        }

        @Test
        @DisplayName("addObserver con null → NullPointerException")
        void addObserver_ConNull_LanciaEccezione() {
            assertThrows(NullPointerException.class, () -> context.addObserver(null));
        }

        @Test
        @DisplayName("removeObserver con null → NullPointerException")
        void removeObserver_ConNull_LanciaEccezione() {
            assertThrows(NullPointerException.class, () -> context.removeObserver(null));
        }

        @Test
        @DisplayName("Observer duplicato non viene registrato due volte")
        void observer_Duplicato_NonRegistratoDueVolte() throws InterruptedException {
            context.addObserver(testObserver);
            context.addObserver(testObserver); // duplicato

            context.loadTrack(sampleTrack);
            context.play();

            Thread.sleep(1500);

            context.pause();

            // Se fosse registrato due volte, le notifiche sarebbero il doppio
            // Contiamo le notifiche al secondo 1 (dovrebbero esserci 2: una dal loop, una dal pause)
            long notificheAlSecondo1 = notifiche.stream()
                    .filter(n -> n[0] == 1)
                    .count();
            assertEquals(2, notificheAlSecondo1,
                    "L'observer duplicato non deve ricevere notifiche doppie");
        }
    }

    // =========================================================================
    // Caricamento traccia singola
    // =========================================================================

    @Nested
    @DisplayName("Caricamento traccia singola")
    class CaricamentoTraccia {

        @Test
        @DisplayName("loadTrack imposta la traccia corrente e lo stato a PausedState")
        void loadTrack_ImpostaTraccia() {
            context.loadTrack(sampleTrack);

            assertEquals(sampleTrack, context.getCurrentTrack());
            assertEquals(0, context.getCurrentTrackIndex());
            assertEquals(1, context.getTracks().size());
            assertInstanceOf(PausedState.class, context.getState());
        }

        @Test
        @DisplayName("loadTrack con null → NullPointerException")
        void loadTrack_ConNull_LanciaEccezione() {
            assertThrows(NullPointerException.class, () -> context.loadTrack(null));
        }

        @Test
        @DisplayName("loadTrack resetta lo stato a PausedState anche se era Playing")
        void loadTrack_ResetStatoDaPlaying() {
            context.loadTrack(sampleTrack);
            context.play();
            assertInstanceOf(PlayingState.class, context.getState());

            context.loadTrack(sampleTrack2);
            assertInstanceOf(PausedState.class, context.getState());
            assertEquals(sampleTrack2, context.getCurrentTrack());
        }
    }

    // =========================================================================
    // Caricamento playlist
    // =========================================================================

    @Nested
    @DisplayName("Caricamento playlist")
    class CaricamentoPlaylist {

        @Test
        @DisplayName("loadPlaylist carica le tracce e punta alla prima")
        void loadPlaylist_CaricaTracce() {
            Playlist playlist = new Playlist("Test Playlist");
            playlist.addTrack(sampleTrack);
            playlist.addTrack(sampleTrack2);
            playlist.addTrack(sampleTrack3);
            context.loadPlaylist(playlist);

            assertEquals(3, context.getTracks().size());
            assertEquals(0, context.getCurrentTrackIndex());
            assertEquals(sampleTrack, context.getCurrentTrack());
            assertInstanceOf(PausedState.class, context.getState());
        }

        @Test
        @DisplayName("loadPlaylist con null → NullPointerException")
        void loadPlaylist_ConNull_LanciaEccezione() {
            assertThrows(NullPointerException.class, () -> context.loadPlaylist(null));
        }

        @Test
        @DisplayName("loadPlaylist con lista vuota → IllegalArgumentException")
        void loadPlaylist_ConListaVuota_LanciaEccezione() {
            Playlist emptyPlaylist = new Playlist("Empty Playlist");
            assertThrows(IllegalArgumentException.class, () -> context.loadPlaylist(emptyPlaylist));
        }
    }
}
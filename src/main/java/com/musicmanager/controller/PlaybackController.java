package com.musicmanager.controller;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.PlaybackMode;
import com.musicmanager.model.playback.strategy.LoopMode;
import com.musicmanager.model.playback.strategy.LoopStrategy;
import com.musicmanager.model.playback.strategy.PlaybackStrategy;
import com.musicmanager.model.playback.strategy.SequentialStrategy;
import com.musicmanager.model.playback.strategy.ShuffleStrategy;
import com.musicmanager.model.playback.state.PlaybackContext;
import com.musicmanager.view.PlaybackView;

/**
 * Controller dei controlli di riproduzione. Collega gli eventi della View al
 * Model lungo due assi complementari, frutto dell'integrazione delle due linee
 * di sviluppo (Task T13.3, T14.2, T15.2):
 * <ul>
 *   <li><strong>Selezione della modalità (Strategy + Observer):</strong> collega
 *       la {@link PlaybackView} al {@link PlaybackEngine} (Context dello Strategy
 *       e Subject Observer della modalità);</li>
 *   <li><strong>Avanzamento della riproduzione (State):</strong> inoltra le
 *       richieste di skip al {@link PlaybackContext} (Context del pattern State).</li>
 * </ul>
 *
 * <h2>Wiring della modalità (View ↔ PlaybackEngine)</h2>
 * <p>È l'<strong>unico</strong> componente a conoscere sia la View sia la
 * specifica implementazione del Model: il Context {@link PlaybackEngine} e le
 * strategie concrete ({@link SequentialStrategy}, {@link ShuffleStrategy},
 * {@link LoopStrategy}). Realizza un wiring bidirezionale:</p>
 * <ul>
 *   <li><strong>View → Model:</strong> alla selezione di una modalità, il
 *       Controller costruisce la {@link PlaybackStrategy} corrispondente e la
 *       inietta nel motore tramite il setter mode-aware
 *       {@link PlaybackEngine#setStrategy(PlaybackStrategy, PlaybackMode)};</li>
 *   <li><strong>Model → View:</strong> registra la View come Observer del motore
 *       ({@link PlaybackEngine#addPlaybackListener}), così che il cambio di
 *       modalità si rifletta in tempo reale sui controlli grafici.</li>
 * </ul>
 *
 * <h2>Propagazione al PlaybackContext (bridge Iterator/Strategy)</h2>
 * <p>Oltre a iniettare la strategia nel {@link PlaybackEngine} (per il
 * tracciamento della modalità e la notifica Observer), il Controller propaga la
 * stessa strategia al {@link PlaybackContext} tramite
 * {@link PlaybackContext#setPlaybackStrategy(PlaybackStrategy)}, che ricostruisce
 * a caldo l'{@code StrategyPlaylistIterator} senza interrompere la traccia in
 * corso. In questo modo l'avanzamento automatico (fine traccia) e lo skip
 * manuale seguono immediatamente la nuova modalità.</p>
 *
 * <p><strong>Single source of truth:</strong> né la View né il Controller
 * conservano lo stato della modalità. Il toggle del Loop deriva il proprio
 * prossimo stato leggendo la modalità corrente dal Model
 * ({@link PlaybackEngine#getCurrentMode()}), che resta l'unico detentore dello
 * stato.</p>
 *
 * <p><strong>Separation of Concerns:</strong> la logica di selezione della
 * modalità risiede interamente nel Controller; la View espone solo i controlli,
 * inoltra l'evento utente e si aggiorna passivamente come Observer.</p>
 *
 * @see PlaybackView
 * @see PlaybackEngine
 * @see PlaybackContext
 * @see PlaybackMode
 * @see SequentialStrategy
 * @see ShuffleStrategy
 * @see LoopStrategy
 */
public class PlaybackController {

    private static final Logger logger = LoggerFactory.getLogger(PlaybackController.class);

    private final PlaybackEngine playbackEngine;
    private final PlaybackView playbackView;
    private final PlaybackContext playbackContext;

    /**
     * Costruisce il Controller unificato che gestisce sia la selezione della
     * modalità di riproduzione (Strategy/Observer) sia l'avanzamento (State/Skip).
     *
     * <p>Il costruttore aggancia i listener della View agli handler del
     * Controller e registra la View come Observer del motore per il feedback
     * real-time della modalità attiva.</p>
     *
     * @param playbackEngine  Context/Subject del Model (Strategy + Observer); non {@code null}
     * @param playbackView    View dei controlli di riproduzione; non {@code null}
     * @param playbackContext Context del pattern State (thread di riproduzione); non {@code null}
     * @throws NullPointerException se una delle dipendenze è {@code null}
     */
    public PlaybackController(PlaybackEngine playbackEngine, PlaybackView playbackView,
                              PlaybackContext playbackContext) {
        this.playbackEngine = Objects.requireNonNull(playbackEngine, "Il PlaybackEngine non può essere null");
        this.playbackView = Objects.requireNonNull(playbackView, "La PlaybackView non può essere null");
        this.playbackContext = Objects.requireNonNull(playbackContext, "Il PlaybackContext non può essere null");
        bindListeners();
    }

    /**
     * Aggancia gli handler del Controller agli eventi della View (input) e
     * registra la View come Observer del motore (output), realizzando il wiring
     * bidirezionale MVC.
     */
    private void bindListeners() {
        playbackView.addSequentialModeListener(this::onSequentialModeSelected);
        playbackView.addShuffleModeListener(this::onShuffleModeSelected);
        playbackView.addLoopModeListener(this::onLoopToggled);
        // La View è Observer del Model: riceverà onPlaybackModeChanged ad ogni cambio.
        playbackEngine.addPlaybackListener(playbackView);
    }

    /**
     * Handler dell'evento "Modalità Sequenziale": applica
     * {@link PlaybackMode#SEQUENTIAL}.
     */
    private void onSequentialModeSelected() {
        applyMode(PlaybackMode.SEQUENTIAL);
    }

    /**
     * Handler dell'evento "Modalità Shuffle": applica
     * {@link PlaybackMode#SHUFFLE}.
     */
    private void onShuffleModeSelected() {
        applyMode(PlaybackMode.SHUFFLE);
    }

    /**
     * Handler del toggle "Modalità Loop coda": alterna tra la modalità corrente
     * e il loop dell'intera coda. Se il loop coda è già attivo, torna alla
     * modalità Sequenziale; altrimenti attiva il loop coda.
     *
     * <p>Il loop della <em>singola traccia</em> non fa parte di questo toggle:
     * è un'azione contestuale alla traccia, accessibile dalla colonna Azioni
     * della tabella tramite {@link #handleLoopSingleTrack(com.musicmanager.model.entities.Track)}.</p>
     */
    private void onLoopToggled() {
        applyMode(nextLoopState(playbackEngine.getCurrentMode()));
    }

    /**
     * Calcola lo stato successivo del toggle Loop (2-state: off ↔ loop coda)
     * a partire dalla modalità corrente (letta dal Model, unica fonte di verità).
     *
     * @param current modalità attualmente attiva, oppure {@code null} se nessuna
     *                modalità è ancora stata applicata
     * @return la prossima modalità nella sequenza del toggle Loop
     */
    private PlaybackMode nextLoopState(PlaybackMode current) {
        if (current == PlaybackMode.LOOP_ENTIRE_QUEUE) {
            return PlaybackMode.SEQUENTIAL;
        }
        // Da Sequenziale, Shuffle, Loop traccia o stato iniziale → loop coda.
        return PlaybackMode.LOOP_ENTIRE_QUEUE;
    }

    /**
     * Punto di applicazione centralizzato (DRY) di una modalità: costruisce la
     * strategia concreta corrispondente e la inietta sia nel motore (per il
     * tracciamento della modalità e la notifica Observer) sia nel contesto di
     * riproduzione (per il bridge Iterator/Strategy a caldo).
     *
     * @param mode modalità di riproduzione da attivare
     */
    private void applyMode(PlaybackMode mode) {
        PlaybackStrategy strategy = strategyFor(mode);
        // 1. Inietta nel PlaybackEngine (Strategy Context + Observer notification)
        playbackEngine.setStrategy(strategy, mode);
        // 2. Propaga al PlaybackContext (ricostruisce l'iteratore a caldo)
        playbackContext.setPlaybackStrategy(strategy);
        logger.debug("Modalità di riproduzione impostata: {}", mode);
    }

    /**
     * Mappa una {@link PlaybackMode} sulla {@link PlaybackStrategy} concreta che
     * la realizza. È l'unico punto che conosce le implementazioni concrete delle
     * strategie: il Context resta così libero da costrutti condizionali sulla
     * modalità (Open/Closed). Una nuova istanza per ogni selezione garantisce un
     * ciclo pulito anche per le strategie stateful (es. {@link ShuffleStrategy}).
     *
     * @param mode modalità richiesta
     * @return una nuova strategia concreta corrispondente alla modalità
     */
    private PlaybackStrategy strategyFor(PlaybackMode mode) {
        return switch (mode) {
            case SEQUENTIAL -> new SequentialStrategy();
            case SHUFFLE -> new ShuffleStrategy();
            case LOOP_SINGLE_TRACK -> new LoopStrategy(LoopMode.SINGLE_TRACK);
            case LOOP_ENTIRE_QUEUE -> new LoopStrategy(LoopMode.ENTIRE_QUEUE);
        };
    }

    /**
     * Gestisce l'azione di Skip. Inoltra la richiesta al contesto di
     * riproduzione (pattern State).
     */
    public void handleSkip() {
        playbackContext.skipTrack();
    }

    /**
     * Gestisce l'azione "Loop singola traccia" richiesta dalla colonna Azioni
     * della tabella. Carica la traccia nel contesto e applica la modalità
     * {@link PlaybackMode#LOOP_SINGLE_TRACK}.
     *
     * @param track la traccia da mettere in loop; non {@code null}
     */
    public void handleLoopSingleTrack(com.musicmanager.model.entities.Track track) {
        java.util.Objects.requireNonNull(track, "La traccia non può essere null");
        playbackContext.loadTrack(track);
        applyMode(PlaybackMode.LOOP_SINGLE_TRACK);
        playbackContext.play();
        logger.debug("Loop singola traccia attivato: \"{}\"", track.getTitle());
    }
}

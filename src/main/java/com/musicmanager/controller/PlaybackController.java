package com.musicmanager.controller;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.playback.LoopMode;
import com.musicmanager.model.playback.LoopStrategy;
import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.PlaybackMode;
import com.musicmanager.model.playback.PlaybackStrategy;
import com.musicmanager.model.playback.SequentialStrategy;
import com.musicmanager.model.playback.ShuffleStrategy;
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
     * Costruisce il Controller per la gestione della modalità di riproduzione,
     * agganciando i listener della View al Model e registrando la View come
     * Observer del motore.
     *
     * @param playbackEngine Context/Subject del Model; non {@code null}
     * @param playbackView   View dei controlli di riproduzione; non {@code null}
     * @throws NullPointerException se una delle dipendenze è {@code null}
     */
    public PlaybackController(PlaybackEngine playbackEngine, PlaybackView playbackView) {
        this.playbackEngine = Objects.requireNonNull(playbackEngine, "Il PlaybackEngine non può essere null");
        this.playbackView = Objects.requireNonNull(playbackView, "La PlaybackView non può essere null");
        this.playbackContext = null;
        bindListeners();
    }

    /**
     * Costruisce il Controller per la gestione dell'avanzamento della
     * riproduzione, associandolo al contesto di riproduzione (pattern State).
     *
     * @param playbackContext il contesto di riproduzione (Model); non {@code null}
     * @throws IllegalArgumentException se {@code playbackContext} è {@code null}
     */
    public PlaybackController(PlaybackContext playbackContext) {
        if (playbackContext == null) {
            throw new IllegalArgumentException("PlaybackContext non può essere null");
        }
        this.playbackContext = playbackContext;
        this.playbackEngine = null;
        this.playbackView = null;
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
     * Handler del toggle "Modalità Loop": fa avanzare ciclicamente lo stato del
     * loop a partire dalla modalità corrente del Model. La sequenza del toggle è
     * <em>nessun loop → loop coda → loop traccia → nessun loop</em>, dove "nessun
     * loop" corrisponde al ritorno alla riproduzione {@link PlaybackMode#SEQUENTIAL}.
     */
    private void onLoopToggled() {
        applyMode(nextLoopState(playbackEngine.getCurrentMode()));
    }

    /**
     * Calcola lo stato successivo del toggle Loop a partire dalla modalità
     * corrente (letta dal Model, unica fonte di verità).
     *
     * @param current modalità attualmente attiva, oppure {@code null} se nessuna
     *                modalità è ancora stata applicata
     * @return la prossima modalità nella sequenza del toggle Loop
     */
    private PlaybackMode nextLoopState(PlaybackMode current) {
        if (current == PlaybackMode.LOOP_ENTIRE_QUEUE) {
            return PlaybackMode.LOOP_SINGLE_TRACK;
        }
        if (current == PlaybackMode.LOOP_SINGLE_TRACK) {
            return PlaybackMode.SEQUENTIAL;
        }
        // Non in loop (Sequenziale, Shuffle o stato iniziale): si entra nel ciclo.
        return PlaybackMode.LOOP_ENTIRE_QUEUE;
    }

    /**
     * Punto di applicazione centralizzato (DRY) di una modalità: costruisce la
     * strategia concreta corrispondente e la inietta nel motore tramite il
     * setter mode-aware, che provvede a notificare gli Observer.
     *
     * @param mode modalità di riproduzione da attivare
     */
    private void applyMode(PlaybackMode mode) {
        playbackEngine.setStrategy(strategyFor(mode), mode);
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
}

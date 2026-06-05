package com.musicmanager.controller;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.SequentialStrategy;
import com.musicmanager.model.playback.ShuffleStrategy;
import com.musicmanager.view.PlaybackView;

/**
 * Controller dei controlli di riproduzione: collega gli eventi della
 * {@link PlaybackView} alle modifiche di stato del Model {@link PlaybackEngine}
 * (Task T13.3, T14.2).
 *
 * <p>È l'<strong>unico</strong> componente a conoscere sia la View sia la
 * specifica implementazione del Model: il Context {@link PlaybackEngine} e le
 * strategie concrete ({@link SequentialStrategy}, {@link ShuffleStrategy}).
 * Realizza il binding previsto da US-13/US-14: quando l'utente seleziona una
 * modalità, il Controller imposta la strategia corrispondente sul motore
 * tramite injection della strategy.</p>
 *
 * <p><strong>Separation of Concerns:</strong> la logica di selezione della
 * modalità risiede interamente nel Controller; la View espone solo i controlli
 * e inoltra l'evento utente.</p>
 *
 * @see PlaybackView
 * @see PlaybackEngine
 * @see SequentialStrategy
 * @see ShuffleStrategy
 */
public class PlaybackController {

    private static final Logger logger = LoggerFactory.getLogger(PlaybackController.class);

    private final PlaybackEngine playbackEngine;
    private final PlaybackView playbackView;

    /**
     * Costruisce il Controller agganciando i listener della View al Model.
     *
     * @param playbackEngine Context del pattern Strategy (Model); non {@code null}
     * @param playbackView   View dei controlli di riproduzione; non {@code null}
     * @throws NullPointerException se una delle dipendenze è {@code null}
     */
    public PlaybackController(PlaybackEngine playbackEngine, PlaybackView playbackView) {
        this.playbackEngine = Objects.requireNonNull(playbackEngine, "Il PlaybackEngine non può essere null");
        this.playbackView = Objects.requireNonNull(playbackView, "La PlaybackView non può essere null");
        bindListeners();
    }

    /**
     * Aggancia gli handler del Controller agli eventi esposti dalla View.
     */
    private void bindListeners() {
        playbackView.addSequentialModeListener(this::onSequentialModeSelected);
        playbackView.addShuffleModeListener(this::onShuffleModeSelected);
    }

    /**
     * Handler dell'evento "Modalità Sequenziale": inietta nel motore una nuova
     * {@link SequentialStrategy}. La strategia è stateless, quindi una nuova
     * istanza per ogni selezione è sicura e priva di effetti collaterali.
     */
    private void onSequentialModeSelected() {
        playbackEngine.setStrategy(new SequentialStrategy());
        logger.debug("Modalità di riproduzione impostata: Sequenziale");
    }

    /**
     * Handler dell'evento "Modalità Shuffle": inietta nel motore una nuova
     * {@link ShuffleStrategy}. Trattandosi di una strategia <strong>stateful</strong>
     * (mantiene la permutazione e il cursore del ciclo corrente), creare una
     * nuova istanza a ogni selezione garantisce l'avvio di un ciclo Shuffle
     * pulito, privo di residui dello stato precedente.
     */
    private void onShuffleModeSelected() {
        playbackEngine.setStrategy(new ShuffleStrategy());
        logger.debug("Modalità di riproduzione impostata: Shuffle");
    }
}

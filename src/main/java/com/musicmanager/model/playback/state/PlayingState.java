package com.musicmanager.model.playback.state;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stato concreto <strong>"in riproduzione"</strong> del pattern State: modella
 * il {@link PlaybackContext} mentre una traccia è attivamente in esecuzione.
 *
 * <p>In questo stato una nuova richiesta di {@code play} è illegittima (la
 * traccia è già in corso), mentre una richiesta di {@code pause} sospende la
 * riproduzione conservando la posizione corrente e fa transitare il Context allo
 * stato {@link PausedState}.</p>
 *
 * <p><strong>Vincolo MVC:</strong> classe puramente Model, priva di riferimenti
 * a View o Controller.</p>
 *
 * @see PlaybackState
 * @see PausedState
 * @see PlaybackContext
 */
public class PlayingState implements PlaybackState {
    private static final Logger logger = LoggerFactory.getLogger(PlayingState.class);

    /**
     * {@inheritDoc}
     *
     * <p>Operazione non ammessa: nello stato "in riproduzione" la traccia è già
     * in esecuzione.</p>
     *
     * @throws IllegalStateException sempre, poiché la traccia è già in riproduzione
     */
    @Override
    public void play(PlaybackContext context) {
        logger.info("Riproduzione già attiva.");
        throw new IllegalStateException("La traccia è già in riproduzione.");
    }

    /**
     * {@inheritDoc}
     *
     * <p>Sospende il thread di riproduzione preservando il secondo corrente, fa
     * transitare il Context a {@link PausedState} e notifica gli Observer del
     * cambio di stato.</p>
     */
    @Override
    public void pause(PlaybackContext context) {
        context.stopPlayback();
        logger.info("Pausa della traccia: \"{}\" — {}",
                context.getCurrentTrack().getTitle(),
                context.getCurrentTrack().getAuthor());
        context.setState(new PausedState());
        context.notifyObservers();
    }

    /**
     * Restituisce l'etichetta testuale dello stato, utile per logging e test.
     *
     * @return la costante {@code "PLAYING"}
     */
    @Override
    public String toString() {
        return "PLAYING";
    }
}

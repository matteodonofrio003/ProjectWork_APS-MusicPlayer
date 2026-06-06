package com.musicmanager.model.playback.state;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stato concreto <strong>"in pausa"</strong> del pattern State: modella il
 * {@link PlaybackContext} quando la riproduzione è sospesa oppure non è ancora
 * iniziata.
 *
 * <p>È lo stato iniziale del Context. In questo stato una richiesta di
 * {@code play} riprende (o avvia) la riproduzione della traccia corrente dalla
 * posizione conservata e fa transitare il Context allo stato
 * {@link PlayingState}, mentre una richiesta di {@code pause} è illegittima (la
 * riproduzione è già sospesa).</p>
 *
 * <p><strong>Vincolo MVC:</strong> classe puramente Model, priva di riferimenti
 * a View o Controller.</p>
 *
 * @see PlaybackState
 * @see PlayingState
 * @see PlaybackContext
 */
public class PausedState implements PlaybackState {
    private static final Logger logger = LoggerFactory.getLogger(PausedState.class);

    /**
     * {@inheritDoc}
     *
     * <p>Avvia (o riprende) la riproduzione della traccia corrente dalla
     * posizione conservata, fa transitare il Context a {@link PlayingState} e
     * avvia il thread di riproduzione non bloccante.</p>
     *
     * @throws IllegalStateException se nessuna traccia è caricata nel Context
     */
    @Override
    public void play(PlaybackContext context) {
        if (context.getCurrentTrack() == null) {
            throw new IllegalStateException("Nessuna traccia caricata nel contesto di riproduzione.");
        }
        context.getCurrentTrack().play();
        logger.info("Riproduzione della traccia: \"{}\" — {}",
                context.getCurrentTrack().getTitle(),
                context.getCurrentTrack().getAuthor(),
                context.getCurrentSecond());
        context.setState(new PlayingState());
        context.startPlayback();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Operazione non ammessa: nello stato "in pausa" la riproduzione è già
     * sospesa.</p>
     *
     * @throws IllegalStateException sempre, poiché la traccia è già in pausa
     */
    @Override
    public void pause(PlaybackContext context) {
        throw new IllegalStateException("La traccia è già in pausa.");
    }

    /**
     * Restituisce l'etichetta testuale dello stato, utile per logging e test.
     *
     * @return la costante {@code "PAUSED"}
     */
    @Override
    public String toString() {
        return "PAUSED";
    }
}

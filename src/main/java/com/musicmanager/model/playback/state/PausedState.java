package com.musicmanager.model.playback.state;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PausedState implements PlaybackState {
    private static final Logger logger = LoggerFactory.getLogger(PausedState.class);
    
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
    

    @Override
    public void pause(PlaybackContext context) {
        throw new IllegalStateException("La traccia è già in pausa.");
    }
    
    @Override
    public String toString() {
        return "PAUSED";
    }
}

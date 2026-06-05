package com.musicmanager.model.playback.state;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PlayingState implements PlaybackState {
    private static final Logger logger = LoggerFactory.getLogger(PlayingState.class);

    @Override
    public void play(PlaybackContext context) {
        logger.info("Riproduzione già attiva.");
        throw new IllegalStateException("La traccia è già in riproduzione.");
    }

    @Override
    public void pause(PlaybackContext context) {
        context.stopPlayback();
        logger.info("Pausa della traccia: \"{}\" — {}",
                context.getCurrentTrack().getTitle(),
                context.getCurrentTrack().getAuthor());
        context.setState(new PausedState());
        context.notifyObservers();
    }
    
    @Override
    public String toString() {
        return "PLAYING";
    }
}

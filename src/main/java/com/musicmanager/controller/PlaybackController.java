package com.musicmanager.controller;

import com.musicmanager.model.playback.state.PlaybackContext;

/**
 * Controller dedicato alla gestione degli eventi di riproduzione.
 * Inoltra le richieste della View al Model (PlaybackContext).
 */
public class PlaybackController {
    private final PlaybackContext playbackContext;

    /**
     * Crea un nuovo PlaybackController associato al contesto di riproduzione.
     * @param playbackContext il contesto di riproduzione (Model)
     */
    public PlaybackController(PlaybackContext playbackContext) {
        if (playbackContext == null) {
            throw new IllegalArgumentException("PlaybackContext non può essere null");
        }
        this.playbackContext = playbackContext;
    }

    /**
     * Gestisce l'azione di Skip. Inoltra la richiesta al contesto di riproduzione.
     */
    public void handleSkip() {
        playbackContext.skipTrack();
    }
}

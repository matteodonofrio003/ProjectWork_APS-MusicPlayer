package com.musicmanager.controller;

import com.musicmanager.model.playback.PlaybackEngine;

/**
 * Controller dedicato alla gestione degli eventi di riproduzione.
 * Inoltra le richieste della View al Model (PlaybackEngine).
 */
public class PlaybackController {
    private final PlaybackEngine playbackEngine;

    /**
     * Crea un nuovo PlaybackController associato al motore di riproduzione.
     * @param playbackEngine il motore di riproduzione (Model)
     */
    public PlaybackController(PlaybackEngine playbackEngine) {
        if (playbackEngine == null) {
            throw new IllegalArgumentException("PlaybackEngine non può essere null");
        }
        this.playbackEngine = playbackEngine;
    }

    /**
     * Gestisce l'azione di Skip. Inoltra la richiesta al motore di riproduzione.
     */
    public void handleSkip() {
        playbackEngine.skipTrack();
    }
}

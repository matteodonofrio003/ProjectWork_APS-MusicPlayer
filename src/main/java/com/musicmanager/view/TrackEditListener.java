package com.musicmanager.view;

import com.musicmanager.model.entities.Track;

/**
 * Listener per intercettare i tentativi di modifica degli attributi 
 * di una traccia direttamente dalla tabella (JTable).
 */
public interface TrackEditListener {
    /**
     * Invocato quando l'utente tenta di modificare i metadati di una traccia.
     */
    void onTrackEdited(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre, int newYear);
}

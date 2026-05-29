package com.musicmanager.view.observers;

import com.musicmanager.model.entities.Track;

/**
 * Interfaccia per il pattern Observer prevista nell'architettura.
 * Permette alla View di essere notificata degli aggiornamenti di riproduzione.
 */
public interface PlaybackObserver {
    void update(Track track, int time);
}

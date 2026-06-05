package com.musicmanager.model.playback;

import com.musicmanager.model.entities.PlaylistIterator;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Motore di riproduzione. Gestisce l'avanzamento dei brani
 * utilizzando il PlaylistIterator e notifica gli observer (View/Controller)
 * sui cambiamenti di stato.
 */
public class PlaybackEngine {
    private PlaylistIterator currentIterator;
    private final List<PlaybackObserver> observers;

    public PlaybackEngine() {
        this.observers = new ArrayList<>();
    }

    /**
     * Imposta l'iteratore corrente per la riproduzione della playlist.
     * @param iterator l'iteratore della playlist
     */
    public void setIterator(PlaylistIterator iterator) {
        this.currentIterator = iterator;
    }

    /**
     * Registra un nuovo observer per ricevere aggiornamenti di riproduzione.
     * @param observer l'observer da aggiungere
     */
    public void addObserver(PlaybackObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /**
     * Rimuove un observer precedentemente registrato.
     * @param observer l'observer da rimuovere
     */
    public void removeObserver(PlaybackObserver observer) {
        observers.remove(observer);
    }

    /**
     * Notifica tutti gli observer registrati sul cambio di traccia.
     * @param track la nuova traccia in riproduzione, o null se la riproduzione è terminata.
     */
    private void notifyObservers(Track track) {
        for (PlaybackObserver observer : observers) {
            observer.update(track, 0);
        }
    }

    /**
     * Passa alla traccia successiva utilizzando l'iteratore.
     * Se c'è una traccia successiva, la estrae e notifica gli observer.
     * Se l'iteratore ha raggiunto la fine (o non è impostato), notifica null
     * indicando la fine della riproduzione.
     */
    public void skipTrack() {
        if (currentIterator != null && currentIterator.hasNext()) {
            Track nextTrack = currentIterator.next();
            notifyObservers(nextTrack);
        } else {
            // Fine della playlist o iteratore non impostato
            notifyObservers(null);
        }
    }
}

package com.musicmanager.model.entities;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * Implementazione concreta di {@link PlaylistIterator} per scorrere
 * sequenzialmente i brani di una playlist dall'inizio alla fine.
 */
public class SequentialPlaylistIterator implements PlaylistIterator {
    private final List<Track> tracks;
    private int position = 0;

    /**
     * Inizializza l'iterator con la lista dei brani e un indice di partenza.
     *
     * @param tracks Lista dei brani da scorrere
     * @param startIndex Indice da cui iniziare a scorrere
     */
    public SequentialPlaylistIterator(List<Track> tracks, int startIndex) {
        this.tracks = tracks;
        this.position = Math.max(0, startIndex);
    }

    /**
     * Inizializza l'iterator con la lista dei brani partendo dall'inizio.
     *
     * @param tracks Lista dei brani da scorrere
     */
    public SequentialPlaylistIterator(List<Track> tracks) {
        this(tracks, 0);
    }

    @Override
    public boolean hasNext() {
        return position < tracks.size();
    }

    @Override
    public Track next() {
        if (!hasNext()) {
            throw new NoSuchElementException("Nessun altro brano nella playlist.");
        }
        return tracks.get(position++);
    }
}

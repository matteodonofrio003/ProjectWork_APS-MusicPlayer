package com.musicmanager.model.entities;

/**
 * Contratto dell'entità di dominio Track.
 *
 * <p>Espone gli attributi della traccia con la nomenclatura adottata dal
 * Model ({@code getAuthor()}, {@code getDuration()}, {@code getYear()}) e
 * l'operazione di riproduzione {@link #play()}.</p>
 *
 * <p>Estende {@link ITrack}, il contratto di sola lettura atteso dalla
 * View e dal Controller. In questo modo qualsiasi {@code Track} è
 * utilizzabile direttamente come {@link ITrack} senza adattatori per la
 * singola traccia: i <i>bridge method</i> richiesti da {@link ITrack}
 * sono forniti centralmente da {@link TrackBase}.</p>
 */
public interface Track extends ITrack {
    String getTitle();
    String getAuthor();
    int getDuration();
    String getGenre();
    int getYear();
    void play();
}

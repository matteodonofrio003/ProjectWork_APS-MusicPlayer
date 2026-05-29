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
public interface Track {
    String getTitle();
    String getAuthor();
    int getDuration();
    String getGenre();
    int getYear();
    void play();

    /**
     * Aggiorna i metadati della traccia.
     * I nuovi dati devono essere sottoposti a rigorosa validazione.
     *
     * @param title    Nuovo titolo
     * @param author   Nuovo autore
     * @param duration Nuova durata in secondi
     * @param genre    Nuovo genere musicale
     * @param year     Nuovo anno di pubblicazione
     * @throws IllegalArgumentException se uno o più parametri non sono validi
     */
    void updateMetadata(String title, String author, int duration, String genre, int year);
}

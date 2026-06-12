package com.musicmanager.model.entities;

/**
 * Contratto dell'entità di dominio Track.
 *
 * <p>Espone gli attributi della traccia con la nomenclatura adottata dal
 * Model ({@code getAuthor()}, {@code getDuration()}, {@code getYear()}),
 * l'operazione di riproduzione {@link #play()} e l'aggiornamento sicuro dei
 * metadati {@link #updateMetadata(String, String, int, String, int)}.</p>
 *
 * <p>È il contratto unico delle tracce condiviso tra Model, Controller e
 * View: ogni traccia concreta lo soddisfa tramite la catena
 * {@code TrackBase → Track}.</p>
 *
 * <p><b>Nota sull'uguaglianza:</b> le implementazioni di {@code equals()} in
 * {@link TrackBase} confrontano due tracce per titolo + autore (case-insensitive).
 * Questa semantica è funzionale al rilevamento dei duplicati in playlist e
 * catalogo: non rappresenta una vera identità univoca della traccia.</p>
 */
public interface Track {
    String getTitle();
    String getAuthor();
    int getDuration();
    String getGenre();
    int getYear();
    void play();
    int getPlayCount();
    void incrementPlayCount();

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

package com.musicmanager.model.entities;

import java.util.Set;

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
     * Restituisce i {@link VisualTag} associati alla traccia in sola lettura.
     *
     * <p>La collezione restituita è una vista non modificabile: ogni tentativo
     * di alterarla solleva {@link UnsupportedOperationException}, preservando
     * l'incapsulamento dello stato interno. La mutazione dei tag è consentita
     * unicamente tramite {@link #addTag(VisualTag)} e
     * {@link #removeTag(VisualTag)}.</p>
     *
     * @return insieme non modificabile dei tag visivi della traccia
     *         (vuoto se nessun tag è associato)
     */
    Set<VisualTag> getTags();

    /**
     * Associa un {@link VisualTag} alla traccia.
     *
     * <p>L'operazione è idempotente: poiché i tag sono mantenuti in un insieme,
     * aggiungere un tag già presente non altera lo stato. Il valore restituito
     * segnala se la mutazione ha effettivamente modificato l'insieme; spetta al
     * Model di coordinamento (il Subject che detiene gli observer) emettere la
     * notifica alla View solo in caso di cambiamento effettivo.</p>
     *
     * @param tag il tag da aggiungere; non può essere {@code null}
     * @return {@code true} se il tag è stato aggiunto (insieme modificato),
     *         {@code false} se era già presente
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    boolean addTag(VisualTag tag);

    /**
     * Rimuove un {@link VisualTag} dalla traccia.
     *
     * <p>L'operazione è idempotente: rimuovere un tag non presente non altera
     * lo stato. Il valore restituito segnala se la mutazione ha effettivamente
     * modificato l'insieme; spetta al Model di coordinamento (il Subject che
     * detiene gli observer) emettere la notifica alla View solo in caso di
     * cambiamento effettivo.</p>
     *
     * @param tag il tag da rimuovere; non può essere {@code null}
     * @return {@code true} se il tag era presente ed è stato rimosso,
     *         {@code false} se non era presente
     * @throws IllegalArgumentException se {@code tag} è {@code null}
     */
    boolean removeTag(VisualTag tag);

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

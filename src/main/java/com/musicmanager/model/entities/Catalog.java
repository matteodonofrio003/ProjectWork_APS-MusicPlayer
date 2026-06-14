package com.musicmanager.model.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gestisce la collezione globale delle tracce.
 * Rappresenta il Catalogo dell'applicazione come richiesto.
 */
public class Catalog implements TrackCollection {
    private final List<Track> tracks;

    public Catalog() {
        this.tracks = new ArrayList<>();
    }

    /**
     * Inserisce una nuova traccia all'interno del catalogo.
     * Applica la validazione degli attributi (tramite TrackBase) e gestisce i
     * duplicati.
     * 
     * @param title    Titolo della traccia
     * @param author   Autore della traccia
     * @param duration Durata della traccia
     * @param genre    Genere della traccia
     * @param year     Anno di pubblicazione della traccia
     * @throws IllegalArgumentException in caso di dati non validi o traccia
     *                                  duplicata
     */
    @Override
    public void addTrack(String title, String author, int duration, String genre, int year) {
        // La creazione del ProxyTrack invocherà TrackBase che si occuperà della
        // validazione rigorosa
        Track proxyTrack = new ProxyTrack(title, author, duration, genre, year, null);

        // Controllo duplicati: due tracce sono considerate duplicate se hanno stesso
        // titolo e stesso autore
        if (containsDuplicate(title, author, null)) {
            throw new IllegalArgumentException("Errore: La traccia è già presente nel catalogo.");
        }

        tracks.add(proxyTrack);
    }

    /**
     * Reinserisce nel catalogo un'istanza di traccia già esistente.
     *
     * <p>A differenza di {@link #addTrack(String, String, int, String, int)},
     * che crea una nuova {@link ProxyTrack} dai metadati, questo metodo aggiunge
     * direttamente l'istanza fornita: è pensato per il ripristino (Undo, US-16)
     * di una traccia precedentemente rimossa, preservandone il riferimento.</p>
     *
     * @param track la traccia da reinserire; {@code null} è trattato come no-op
     * @throws IllegalArgumentException se nel catalogo è già presente una traccia
     *                                  con lo stesso titolo e autore
     */
    public void addTrack(Track track) {
        if (track == null) {
            return;
        }
        if (containsDuplicate(track.getTitle(), track.getAuthor(), null)) {
            throw new IllegalArgumentException("Errore: La traccia è già presente nel catalogo.");
        }
        tracks.add(track);
    }

    /**
     * Rimuove dal catalogo la traccia specificata.
     *
     * <p>La rimozione avviene per identità/uguaglianza dell'istanza: la
     * traccia passata deve essere una di quelle attualmente presenti nel
     * catalogo (tipicamente ottenuta tramite {@link #getTracks()}).</p>
     *
     * @param track la traccia da rimuovere; {@code null} è tollerato e
     *              trattato come no-op
     * @return {@code true} se la traccia era presente ed è stata rimossa,
     *         {@code false} altrimenti
     */
    @Override
    public boolean removeTrack(Track track) {
        return tracks.remove(track);
    }

    /**
     * Aggiorna i metadati di una traccia esistente nel catalogo.
     * Applica la validazione sui nuovi attributi e garantisce l'assenza di duplicati.
     *
     * @param oldTrack  La traccia esistente da modificare
     * @param newTitle  Nuovo titolo
     * @param newAuthor Nuovo autore
     * @param newDuration Nuova durata
     * @param newGenre  Nuovo genere
     * @param newYear   Nuovo anno
     * @throws IllegalArgumentException in caso di dati non validi, traccia inesistente,
     *                                  o se i nuovi dati creano un duplicato
     */
    public void updateTrack(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre, int newYear) {
        if (oldTrack == null || !tracks.contains(oldTrack)) {
            throw new IllegalArgumentException("Errore: La traccia da modificare non è presente nel catalogo.");
        }

        boolean isIdentityChanged = !oldTrack.getTitle().equalsIgnoreCase(newTitle) ||
                                    !oldTrack.getAuthor().equalsIgnoreCase(newAuthor);

        if (isIdentityChanged && containsDuplicate(newTitle, newAuthor, oldTrack)) {
            throw new IllegalArgumentException("Errore: I nuovi attributi corrispondono a una traccia già presente nel catalogo.");
        }

        // Delega alla logica di aggiornamento sicura integrata nell'entità
        oldTrack.updateMetadata(newTitle, newAuthor, newDuration, newGenre, newYear);
    }

    /**
     * Verifica se nel catalogo è già presente una traccia con lo stesso titolo e
     * autore (confronto case-insensitive), escludendo facoltativamente
     * un'istanza dal controllo.
     *
     * <p>Centralizza il criterio di rilevamento dei duplicati condiviso da
     * {@link #addTrack(String, String, int, String, int)},
     * {@link #addTrack(Track)} e {@link #updateTrack} (principio DRY).</p>
     *
     * @param title   il titolo da confrontare
     * @param author  l'autore da confrontare
     * @param exclude traccia da ignorare nel confronto (es. quella in fase di
     *                modifica), oppure {@code null} per considerare l'intero catalogo
     * @return {@code true} se esiste un duplicato, {@code false} altrimenti
     */
    private boolean containsDuplicate(String title, String author, Track exclude) {
        for (Track t : tracks) {
            if (t != exclude && t.getTitle().equalsIgnoreCase(title) && t.getAuthor().equalsIgnoreCase(author)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return Una lista non modificabile delle tracce presenti nel catalogo.
     */
    @Override
    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }
}

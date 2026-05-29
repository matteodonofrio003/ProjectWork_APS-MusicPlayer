package com.musicmanager.model.entities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gestisce la collezione globale delle tracce.
 * Rappresenta il Catalogo dell'applicazione come richiesto.
 */
public class Catalog {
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
    public void addTrack(String title, String author, int duration, String genre, int year) {
        // La creazione del ProxyTrack invocherà TrackBase che si occuperà della
        // validazione rigorosa
        Track proxyTrack = new ProxyTrack(title, author, duration, genre, year, null);

        // Controllo duplicati: due tracce sono considerate duplicate se hanno stesso
        // titolo e stesso autore
        for (Track t : tracks) {
            if (t.getTitle().equalsIgnoreCase(title) && t.getAuthor().equalsIgnoreCase(author)) {
                throw new IllegalArgumentException("Errore: La traccia è già presente nel catalogo.");
            }
        }

        tracks.add(proxyTrack);
    }

    /**
     * Rimuove dal catalogo la traccia specificata.
     *
     * <p>La rimozione avviene per identità/uguaglianza dell'istanza: la
     * traccia passata deve essere una di quelle attualmente presenti nel
     * catalogo (tipicamente ottenuta tramite {@link #getTracks()}). Il
     * parametro è tipizzato come {@link ITrack} — il contratto di sola
     * lettura del dominio, super-tipo di {@link Track} — così che l'adapter
     * possa delegare la rimozione senza cast.</p>
     *
     * @param track la traccia da rimuovere; {@code null} è tollerato e
     *              trattato come no-op
     * @return {@code true} se la traccia era presente ed è stata rimossa,
     *         {@code false} altrimenti
     */
    public boolean removeTrack(ITrack track) {
        return tracks.remove(track);
    }

    /**
     * @return Una lista non modificabile delle tracce presenti nel catalogo.
     */
    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }
}

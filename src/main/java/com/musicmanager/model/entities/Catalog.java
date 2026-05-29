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
     * @return Una lista non modificabile delle tracce presenti nel catalogo.
     */
    public List<Track> getTracks() {
        return Collections.unmodifiableList(tracks);
    }
}

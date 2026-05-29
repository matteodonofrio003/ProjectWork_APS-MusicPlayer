package com.musicmanager.model.entities;

/**
 * Contratto di sola lettura per l'entità Track del dominio.
 *
 * <p>Questa interfaccia definisce i getter per gli attributi fondamentali
 * di una traccia musicale, come previsto dalla User Story US-02.
 * Il Model concreto (in sviluppo da un altro team-member) dovrà
 * implementare questa interfaccia per garantire la compatibilità
 * con la View e il Controller già esistenti.</p>
 *
 * <p><b>Attributi esposti:</b></p>
 * <ul>
 *   <li>Titolo della traccia</li>
 *   <li>Artista / Autore</li>
 *   <li>Durata in secondi</li>
 *   <li>Genere musicale</li>
 *   <li>Anno di pubblicazione</li>
 * </ul>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 */
public interface ITrack {

    /**
     * Restituisce il titolo della traccia.
     *
     * @return il titolo, mai {@code null}
     */
    String getTitle();

    /**
     * Restituisce il nome dell'artista o autore della traccia.
     *
     * @return il nome dell'artista, mai {@code null}
     */
    String getArtist();

    /**
     * Restituisce la durata della traccia espressa in secondi.
     *
     * @return la durata in secondi, sempre &ge; 0
     */
    int getDurationSeconds();

    /**
     * Restituisce il genere musicale della traccia.
     *
     * @return il genere musicale, mai {@code null}
     */
    String getGenre();

    /**
     * Restituisce l'anno di pubblicazione della traccia.
     *
     * @return l'anno di pubblicazione (es. 2024)
     */
    int getReleaseYear();
}

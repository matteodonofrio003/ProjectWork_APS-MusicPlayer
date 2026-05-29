package com.musicmanager.model.entities;

/**
 * Contratto di sola lettura per l'entità Track del dominio.
 *
 * <p>
 * Questa interfaccia definisce i getter per gli attributi fondamentali
 * di una traccia musicale ed è il <b>contratto stabile</b> attraverso cui
 * la View e il Controller (Passive View MVC, US-02) accedono ai dati di
 * una traccia, senza dipendere dalla nomenclatura interna del Model.
 * </p>
 *
 * <p>
 * Il Model concreto la soddisfa tramite la catena di ereditarietà
 * {@code TrackBase → Track → ITrack}: la classe astratta {@link TrackBase}
 * fornisce i <i>bridge method</i> che mappano i getter di dominio
 * ({@code getAuthor()}, {@code getDuration()}, {@code getYear()}) sui nomi
 * esposti qui. Di conseguenza ogni traccia concreta (es. {@code ProxyTrack})
 * è utilizzabile direttamente come {@code ITrack}.
 * </p>
 *
 * <p>
 * <b>Attributi esposti:</b>
 * </p>
 * <ul>
 * <li>Titolo della traccia</li>
 * <li>Artista / Autore</li>
 * <li>Durata in secondi</li>
 * <li>Genere musicale</li>
 * <li>Anno di pubblicazione</li>
 * </ul>
 *
 * @version 1.1.0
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

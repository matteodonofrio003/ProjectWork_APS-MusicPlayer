package com.musicmanager.model.entities;

import java.time.Year;

/**
 * Classe astratta base che implementa l'interfaccia Track.
 * Contiene la validazione rigorosa degli attributi della traccia.
 */
public abstract class TrackBase implements Track {
    private final String title;
    private final String author;
    private final int duration;
    private final String genre;
    private final int year;

    public TrackBase(String title, String author, int duration, String genre, int year) {
        validateAttributes(title, author, duration, genre, year);
        this.title = title;
        this.author = author;
        this.duration = duration;
        this.genre = genre;
        this.year = year;
    }

    /**
     * Valida i parametri in input lanciando eccezioni in caso di dati non validi.
     */
    private void validateAttributes(String title, String author, int duration, String genre, int year) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Il titolo non può essere vuoto o nullo");
        }
        if (author == null || author.trim().isEmpty()) {
            throw new IllegalArgumentException("L'autore non può essere vuoto o nullo");
        }
        if (genre == null || genre.trim().isEmpty()) {
            throw new IllegalArgumentException("Il genere non può essere vuoto o nullo");
        }
        if (duration <= 0) {
            throw new IllegalArgumentException("La durata deve essere strettamente positiva");
        }
        int currentYear = Year.now().getValue();
        if (year <= 1800 || year > currentYear) {
            throw new IllegalArgumentException("L'anno di pubblicazione deve essere compreso tra 1800 e " + currentYear);
        }
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public String getAuthor() {
        return author;
    }

    @Override
    public int getDuration() {
        return duration;
    }

    @Override
    public String getGenre() {
        return genre;
    }

    @Override
    public int getYear() {
        return year;
    }

    // =========================================================================
    // Bridge methods — adattano la nomenclatura del Model al contratto ITrack
    // atteso da View e Controller. Delegano ai getter originali del dominio.
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>Bridge verso {@link #getAuthor()}: nel dominio l'artista è
     * modellato come "author".</p>
     */
    @Override
    public String getArtist() {
        return getAuthor();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Bridge verso {@link #getDuration()}: la durata del dominio è
     * già espressa in secondi.</p>
     */
    @Override
    public int getDurationSeconds() {
        return getDuration();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Bridge verso {@link #getYear()}: l'anno del dominio coincide con
     * l'anno di pubblicazione.</p>
     */
    @Override
    public int getReleaseYear() {
        return getYear();
    }
}

package com.musicmanager.model.entities;

import java.time.Year;

/**
 * Classe astratta base che implementa l'interfaccia Track.
 * Contiene la validazione rigorosa degli attributi della traccia.
 */
public abstract class TrackBase implements Track {
    private String title;
    private String author;
    private int duration;
    private String genre;
    private int year;
    private int playCount = 0;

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

    @Override
    public int getPlayCount() {
        return playCount;
    }

    @Override
    public void incrementPlayCount() {
        this.playCount++;
    }

    @Override
    public void updateMetadata(String title, String author, int duration, String genre, int year) {
        validateAttributes(title, author, duration, genre, year);
        this.title = title;
        this.author = author;
        this.duration = duration;
        this.genre = genre;
        this.year = year;
        onMetadataUpdated();
    }

    /**
     * Hook invocato dopo l'aggiornamento dei metadati.
     * Consente alle sottoclassi (come ProxyTrack) di invalidare lo stato o 
     * ri-sincronizzare i componenti interni.
     */
    protected void onMetadataUpdated() {
        // Nessuna azione di default
    }

    /**
     * Confronta due tracce basandosi su titolo e autore (case-insensitive).
     * Utilizzato per identificare i duplicati nelle playlist.
     *
     * @param obj l'oggetto da confrontare
     * @return true se titolo e autore coincidono (case-insensitive)
     */
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || !(obj instanceof Track)) return false;
        
        Track other = (Track) obj;
        return this.getTitle().equalsIgnoreCase(other.getTitle()) &&
               this.getAuthor().equalsIgnoreCase(other.getAuthor());
    }

    /**
     * Calcola l'hash code basandosi su titolo e autore (case-insensitive).
     * Coerente con equals() per l'uso in collection come HashSet.
     *
     * @return hash code della traccia
     */
    @Override
    public int hashCode() {
        return (this.getTitle().toLowerCase() + "|" + this.getAuthor().toLowerCase()).hashCode();
    }

}

package com.musicmanager.model.entities;

/**
 * Implementazione immutabile di {@link ITrack} basata su Java {@code record}.
 *
 * <p>Questa classe funge da <b>stub temporaneo</b> (DTO) per il testing e il
 * mocking dell'entità Track, in attesa che il Model reale venga completato
 * dallo sviluppatore dedicato. Essendo un {@code record}, i campi sono
 * automaticamente {@code final} e vengono generati costruttore canonico,
 * {@code equals()}, {@code hashCode()} e {@code toString()}.</p>
 *
 * <p><b>Nota:</b> questa classe sarà deprecata e rimossa non appena
 * il Model reale implementerà direttamente {@link ITrack}.</p>
 *
 * @param title           il titolo della traccia, non {@code null}
 * @param artist          il nome dell'artista, non {@code null}
 * @param durationSeconds la durata in secondi, &ge; 0
 * @param genre           il genere musicale, non {@code null}
 * @param releaseYear     l'anno di pubblicazione
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 */
public record TrackStub(
        String title,
        String artist,
        int durationSeconds,
        String genre,
        int releaseYear
) implements ITrack {

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTitle() {
        return title;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getArtist() {
        return artist;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getDurationSeconds() {
        return durationSeconds;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getGenre() {
        return genre;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getReleaseYear() {
        return releaseYear;
    }
}

package com.musicmanager.model.filter_strategies;

import java.util.ArrayList;
import java.util.List;

import com.musicmanager.model.entities.Track;

/**
 * Strategia concreta di filtraggio che seleziona le tracce in base al
 * <strong>genere musicale</strong>.
 *
 * <p>Il confronto è <em>case-insensitive</em>, coerentemente con la
 * convenzione adottata nel resto del progetto (cfr.
 * {@link com.musicmanager.model.entities.Catalog},
 * {@link com.musicmanager.model.PlaylistManager}).</p>
 *
 * @see TrackFilterStrategy
 */
public class GenreFilterStrategy implements TrackFilterStrategy {

    private final String genre;

    /**
     * Costruisce una strategia di filtraggio per genere.
     *
     * @param genre il genere musicale da usare come criterio di selezione
     * @throws IllegalArgumentException se {@code genre} è {@code null} o vuoto
     */
    public GenreFilterStrategy(String genre) {
        if (genre == null || genre.trim().isEmpty()) {
            throw new IllegalArgumentException("Il genere non può essere vuoto o nullo");
        }
        this.genre = genre.trim();
    }

    /**
     * Filtra le tracce selezionando quelle il cui genere contiene il
     * criterio specificato (confronto case-insensitive).
     *
     * <p>Questo consente una selezione inclusiva: cercando "Rock" si
     * ottengono sia le tracce di genere "Rock" sia quelle di genere
     * "Soft Rock", "Folk Rock", ecc. Cercando "Soft Rock" si ottengono
     * solo le tracce il cui genere contiene esattamente quella sotto-stringa.</p>
     *
     * @param tracks la lista completa delle tracce del catalogo
     * @return una nuova lista contenente le tracce il cui genere contiene
     *         il criterio specificato
     */
    @Override
    public List<Track> filter(List<Track> tracks) {
        List<Track> filtered = new ArrayList<>();
        String genreLower = genre.toLowerCase();
        for (Track track : tracks) {
            if (track.getGenre().toLowerCase().contains(genreLower)) {
                filtered.add(track);
            }
        }
        return filtered;
    }
}

package com.musicmanager.model.filter_strategies;

import java.util.ArrayList;
import java.util.List;

import com.musicmanager.model.entities.Track;

/**
 * Strategia concreta di filtraggio che seleziona le tracce in base
 * all'<strong>anno di pubblicazione</strong>.
 *
 * <p>La validazione dell'anno segue le stesse regole applicate da
 * {@link com.musicmanager.model.entities.TrackBase}: l'anno deve essere
 * compreso tra 1800 (escluso) e l'anno corrente (incluso).</p>
 *
 * @see TrackFilterStrategy
 */
public class YearFilterStrategy implements TrackFilterStrategy {

    private final int year;

    /**
     * Costruisce una strategia di filtraggio per anno di pubblicazione.
     *
     * @param year l'anno da usare come criterio di selezione
     * @throws IllegalArgumentException se {@code year} non è nel range valido
     *                                  (1800 &lt; year &le; anno corrente)
     */
    public YearFilterStrategy(int year) {
        int currentYear = java.time.Year.now().getValue();
        if (year <= 1800 || year > currentYear) {
            throw new IllegalArgumentException(
                "L'anno deve essere compreso tra 1800 e " + currentYear
            );
        }
        this.year = year;
    }

    /**
     * Filtra le tracce selezionando solo quelle il cui anno di pubblicazione
     * corrisponde al criterio.
     *
     * @param tracks la lista completa delle tracce del catalogo
     * @return una nuova lista contenente solo le tracce dell'anno specificato
     */
    @Override
    public List<Track> filter(List<Track> tracks) {
        List<Track> filtered = new ArrayList<>();
        for (Track track : tracks) {
            if (track.getYear() == year) {
                filtered.add(track);
            }
        }
        return filtered;
    }
}

package com.musicmanager.model.filter_strategies;

import java.util.ArrayList;
import java.util.List;

import com.musicmanager.model.entities.Track;
import com.musicmanager.model.entities.VisualTag;

/**
 * Strategia concreta di filtraggio che seleziona le tracce in base alla
 * presenza di uno specifico {@link VisualTag} (criterio introdotto con US-20).
 *
 * <p>Permette la generazione automatica di playlist tematiche basate sui tag
 * visivi, ad esempio tutti i brani contrassegnati come
 * {@link VisualTag#FAVORITE}. Una traccia soddisfa il criterio quando il suo
 * insieme di tag — esposto da {@link Track#getTags()} — contiene il tag
 * target.</p>
 *
 * <p><strong>Riuso (DRY):</strong> implementando {@link TrackFilterStrategy},
 * questa classe si innesta nel medesimo motore di generazione
 * ({@link com.musicmanager.model.CatalogModelAdapter#generatePlaylist}) usato
 * dalle strategie per genere e anno, senza duplicare la logica di iterazione
 * della libreria né quella di creazione della playlist (principio Open/Closed).</p>
 *
 * <p><strong>Vincolo MVC:</strong> appartiene interamente al Model e non ha
 * alcuna dipendenza da View o Controller.</p>
 *
 * @see TrackFilterStrategy
 * @see GenreFilterStrategy
 * @see YearFilterStrategy
 */
public class TagFilterStrategy implements TrackFilterStrategy {

    private final VisualTag targetTag;

    /**
     * Costruisce una strategia di filtraggio per {@link VisualTag}.
     *
     * @param targetTag il tag visivo da usare come criterio di selezione
     * @throws IllegalArgumentException se {@code targetTag} è {@code null}
     */
    public TagFilterStrategy(VisualTag targetTag) {
        if (targetTag == null) {
            throw new IllegalArgumentException("Il VisualTag target non può essere null");
        }
        this.targetTag = targetTag;
    }

    /**
     * Restituisce il {@link VisualTag} usato come criterio di selezione.
     *
     * <p>Espone il tag target così che il Model possa marcare come
     * <em>dinamica</em> la playlist generata da questa strategia, mantenendola
     * poi sincronizzata quando lo stesso tag viene assegnato/rimosso dalle
     * tracce.</p>
     *
     * @return il tag target (mai {@code null})
     */
    public VisualTag getTargetTag() {
        return targetTag;
    }

    /**
     * Filtra le tracce selezionando solo quelle che contengono il
     * {@link VisualTag} target.
     *
     * <p>La lista in ingresso è trattata in sola lettura e viene restituita una
     * nuova lista. Per robustezza, un {@code tracks} {@code null} è gestito
     * come libreria vuota e produce una lista vuota (coerente con il contratto
     * {@link TrackFilterStrategy#filter} che non restituisce mai {@code null}).</p>
     *
     * @param tracks la lista completa delle tracce del catalogo;
     *               {@code null} è tollerato e trattato come lista vuota
     * @return una nuova lista contenente solo le tracce marcate con il tag
     *         target; mai {@code null}, può essere vuota se nessuna traccia
     *         soddisfa il criterio
     */
    @Override
    public List<Track> filter(List<Track> tracks) {
        List<Track> filtered = new ArrayList<>();
        if (tracks == null) {
            return filtered;
        }
        for (Track track : tracks) {
            if (track != null && track.getTags().contains(targetTag)) {
                filtered.add(track);
            }
        }
        return filtered;
    }
}

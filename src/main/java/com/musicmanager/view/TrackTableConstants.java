package com.musicmanager.view;

/**
 * Costanti per la configurazione delle colonne della {@code JTable}
 * nel pannello catalogo tracce.
 *
 * <p>Questa classe centralizza nomi e indici delle colonne, eliminando
 * qualsiasi <i>magic number</i> o stringa hardcoded dal codice della View
 * e del {@link TrackTableModel}. Qualsiasi modifica alla struttura
 * della tabella deve partire da questa classe.</p>
 *
 * <p>La classe è dichiarata {@code final} con costruttore privato
 * per impedire l'istanziazione.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 */
public final class TrackTableConstants {

    // =========================================================================
    // Indici colonne (0-based)
    // =========================================================================

    /** Indice della colonna "Titolo". */
    public static final int COL_INDEX_TITLE = 0;

    /** Indice della colonna "Artista". */
    public static final int COL_INDEX_ARTIST = 1;

    /** Indice della colonna "Durata". */
    public static final int COL_INDEX_DURATION = 2;

    /** Indice della colonna "Genere". */
    public static final int COL_INDEX_GENRE = 3;

    /** Indice della colonna "Anno". */
    public static final int COL_INDEX_YEAR = 4;

    /** Numero totale di colonne nella tabella. */
    public static final int COLUMN_COUNT = 5;

    // =========================================================================
    // Nomi colonne (header)
    // =========================================================================

    /** Nome visualizzato per la colonna del titolo. */
    public static final String COL_NAME_TITLE = "Titolo";

    /** Nome visualizzato per la colonna dell'artista. */
    public static final String COL_NAME_ARTIST = "Artista";

    /** Nome visualizzato per la colonna della durata. */
    public static final String COL_NAME_DURATION = "Durata";

    /** Nome visualizzato per la colonna del genere. */
    public static final String COL_NAME_GENRE = "Genere";

    /** Nome visualizzato per la colonna dell'anno di pubblicazione. */
    public static final String COL_NAME_YEAR = "Anno";

    /**
     * Array ordinato dei nomi delle colonne, indicizzato coerentemente
     * con le costanti {@code COL_INDEX_*}.
     */
    static final String[] COLUMN_NAMES = {
            COL_NAME_TITLE,
            COL_NAME_ARTIST,
            COL_NAME_DURATION,
            COL_NAME_GENRE,
            COL_NAME_YEAR
    };

    /**
     * Costruttore privato — classe non istanziabile.
     *
     * @throws UnsupportedOperationException sempre
     */
    private TrackTableConstants() {
        throw new UnsupportedOperationException(
                "TrackTableConstants is a utility class and must not be instantiated.");
    }
}

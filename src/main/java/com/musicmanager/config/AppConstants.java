package com.musicmanager.config;

/**
 * Costanti globali dell'applicazione Music Playlist Manager.
 *
 * <p>Questa classe funge da unico punto di verità (Single Source of Truth)
 * per tutti i valori costanti a livello applicativo, seguendo il principio
 * di Clean Code per l'eliminazione dei "magic numbers/strings".</p>
 *
 * <p>La classe è dichiarata {@code final} e il costruttore privato lancia
 * {@link UnsupportedOperationException} per impedire qualsiasi istanziazione
 * accidentale o per riflessione.</p>
 *
 * @version 0.1.0
 */
public final class AppConstants {

    /**
     * Costruttore privato — classe non istanziabile.
     *
     * @throws UnsupportedOperationException sempre, per segnalare un uso scorretto
     */
    private AppConstants() {
        throw new UnsupportedOperationException(
                "AppConstants is a utility class and must not be instantiated.");
    }

    // =========================================================================
    // Identità dell'applicazione
    // =========================================================================

    /** Nome visualizzato dell'applicazione. */
    public static final String APP_NAME = "Music Playlist Manager";

    /** Versione corrente del progetto (SemVer). */
    public static final String APP_VERSION = "0.1.0";

    // =========================================================================
    // Playlist
    // =========================================================================

    /** Nome assegnato di default a una nuova playlist senza titolo esplicito. */
    public static final String DEFAULT_PLAYLIST_NAME = "My Playlist";

    /** Numero massimo di tracce consentite in una singola playlist. */
    public static final int MAX_PLAYLIST_SIZE = 1000;
}

package com.musicmanager.model.playback;

/**
 * Modalità di riproduzione <em>visibili all'utente</em> gestite dal
 * {@link PlaybackEngine}.
 *
 * <p>Rappresenta lo stato di alto livello della riproduzione e costituisce la
 * <strong>singola fonte di verità</strong> (single source of truth) che il
 * Model pubblica verso gli Observer tramite
 * {@link PlaybackListener#onPlaybackModeChanged(PlaybackMode)}. La View riflette
 * questo valore senza mantenere alcun flag locale, mentre il Controller lo legge
 * dal Model per orchestrare le transizioni di modalità.</p>
 *
 * <p>Ogni valore corrisponde, sul piano del pattern Strategy, a una specifica
 * {@link com.musicmanager.model.playback.strategy.PlaybackStrategy} concreta; la
 * mappatura modalità → strategia è
 * responsabilità del Controller (composition root delle strategie), così che il
 * Context {@link PlaybackEngine} resti privo di costrutti condizionali sulla
 * modalità (principio Open/Closed).</p>
 *
 * <p><strong>Vincolo MVC:</strong> tipo puramente Model, privo di riferimenti a
 * View o Controller.</p>
 *
 * @see PlaybackListener
 * @see PlaybackEngine
 */
public enum PlaybackMode {

    /** Riproduzione sequenziale: scorre la coda nell'ordine naturale, una volta. */
    SEQUENTIAL,

    /** Riproduzione casuale (Shuffle): copre la coda in ordine pseudo-casuale. */
    SHUFFLE,

    /** Loop sulla <strong>singola traccia</strong>: ripete il brano corrente. */
    LOOP_SINGLE_TRACK,

    /** Loop sull'<strong>intera coda</strong>: a fine coda riparte in modo circolare. */
    LOOP_ENTIRE_QUEUE
}

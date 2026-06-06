package com.musicmanager.model.playback.state;

/**
 * Stato del pattern <em>State</em> (GoF) per il controllo della riproduzione
 * (Play/Pause).
 *
 * <p>Questa interfaccia definisce il contratto comune a tutti gli stati concreti
 * della riproduzione: ogni stato incapsula il comportamento delle operazioni
 * {@link #play(PlaybackContext)} e {@link #pause(PlaybackContext)} nella propria
 * condizione operativa, demandando al {@link PlaybackContext} (Context) la
 * transizione verso lo stato successivo. In questo modo il Context resta privo
 * di flag booleani e di costrutti condizionali (if-else/switch) legati allo
 * stato corrente e nuovi stati possono essere introdotti senza modificare la
 * logica esistente (principio Open/Closed).</p>
 *
 * <p>Gli stati concreti che implementano questa interfaccia sono:</p>
 * <ul>
 *   <li>{@link PlayingState} &mdash; riproduzione attiva;</li>
 *   <li>{@link PausedState} &mdash; riproduzione in pausa.</li>
 * </ul>
 *
 * <p><strong>Vincolo MVC:</strong> tipo puramente Model, privo di riferimenti a
 * View o Controller.</p>
 *
 * @see PlaybackContext
 * @see PlayingState
 * @see PausedState
 */
public interface PlaybackState {

    /**
     * Gestisce la richiesta di avvio/ripresa della riproduzione secondo la
     * semantica dello stato corrente.
     *
     * @param context il {@link PlaybackContext} su cui operare; non {@code null}
     * @throws IllegalStateException se l'operazione non è ammessa nello stato
     *                               corrente (es. riproduzione già attiva, oppure
     *                               nessuna traccia caricata)
     */
    void play(PlaybackContext context);

    /**
     * Gestisce la richiesta di messa in pausa della riproduzione secondo la
     * semantica dello stato corrente.
     *
     * @param context il {@link PlaybackContext} su cui operare; non {@code null}
     * @throws IllegalStateException se l'operazione non è ammessa nello stato
     *                               corrente (es. riproduzione già in pausa)
     */
    void pause(PlaybackContext context);
}

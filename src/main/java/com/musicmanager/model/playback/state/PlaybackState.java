package com.musicmanager.model.playback.state;

/** Interfaccia del pattern State per la gestione degli stati di  riproduzione. 
 * Gli stati concreti che implementano questa interfaccia sono: 
 * <ul>
 * <li>{@link PlayingState} - rappresenta lo stato di riproduzione attiva
 * <li>{@link PausedState} - rappresenta lo stato di riproduzione in pausa
 * </ul>
*/
public interface PlaybackState {
    /**
     * Gestisce la richiesta di avvio/ripresa della riproduzione.
     *
     * @param context il contesto di riproduzione su cui operare
     */
    void play(PlaybackContext context);
    
    /**
     * Gestisce la richiesta di messa in pausa della riproduzione.
     *
     * @param context il contesto di riproduzione su cui operare
     */
    void pause(PlaybackContext context);
}
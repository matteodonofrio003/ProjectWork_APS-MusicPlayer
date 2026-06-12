package com.musicmanager.view.observers;

import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;

/**
 * Interfaccia <em>Observer</em> del pattern <em>Observer</em> (GoF) per gli
 * aggiornamenti <strong>real-time</strong> della riproduzione emessi dal
 * {@link com.musicmanager.model.playback.state.PlaybackContext}, che riveste il
 * ruolo di <em>Subject</em>.
 *
 * <p>Ogni componente della View interessato a riflettere l'avanzamento della
 * riproduzione (traccia corrente e posizione temporale) implementa questa
 * interfaccia e si registra presso il contesto tramite
 * {@link com.musicmanager.model.playback.state.PlaybackContext#addObserver(PlaybackObserver)}.
 * In coerenza con il pattern Observer, il Model notifica i cambiamenti di stato
 * senza conoscere le implementazioni concrete della View: il disaccoppiamento
 * così ottenuto preserva la Separation of Concerns e la testabilità isolata del
 * Model.</p>
 *
 * <p>La View, dipendendo dalla sola <strong>astrazione</strong> di questo
 * contratto Observer, si aggiorna in modo passivo a ogni notifica e non mantiene
 * alcuna copia locale dello stato di riproduzione, che resta detenuto
 * esclusivamente dal Model (single source of truth).</p>
 *
 * @see com.musicmanager.model.playback.state.PlaybackContext
 */
public interface PlaybackObserver {

    /**
     * Invocato dal {@link com.musicmanager.model.playback.state.PlaybackContext}
     * a ogni avanzamento della riproduzione, così che l'Observer possa
     * aggiornarsi in tempo reale (es. barra di avanzamento e traccia corrente).
     *
     * @param track la traccia attualmente in riproduzione, oppure {@code null}
     *              se nessuna traccia è caricata
     * @param time  la posizione corrente della riproduzione, espressa in secondi
     *              (0-based)
     */
    void update(Track track, int time);

    /**
     * Invocato dal {@link com.musicmanager.model.playback.state.PlaybackContext}
     * quando una traccia completa la sua riproduzione in modo naturale e 
     * il relativo contatore di ascolti viene incrementato.
     * 
     * @param track la traccia appena completata
     */
    default void onTrackCompleted(Track track) {}

    /**
     * Invocato dal {@link com.musicmanager.model.playback.state.PlaybackContext}
     * quando viene avviata la riproduzione di una playlist (es. click su "riproduci playlist" o
     * riproduzione di una specifica traccia appartenente ad essa).
     *
     * @param playlist la playlist riprodotta
     */
    default void onPlaylistPlayed(Playlist playlist) {}
}

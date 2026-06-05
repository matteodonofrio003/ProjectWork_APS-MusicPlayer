package com.musicmanager.view;

import com.musicmanager.model.playback.PlaybackListener;

/**
 * Astrazione della View dedicata ai controlli di riproduzione (pattern MVC +
 * Dependency Inversion Principle).
 *
 * <p>Espone due canali complementari:</p>
 * <ul>
 *   <li><strong>Input (View → Controller):</strong> i punti di aggancio per gli
 *       eventi utente di scelta della modalità ({@code addXxxModeListener}). La
 *       View inoltra l'evento grezzo tramite un {@link Runnable} e
 *       <strong>non contiene alcuna logica di selezione</strong> né conoscenza
 *       delle strategie di riproduzione.</li>
 *   <li><strong>Output (Model → View):</strong> estendendo
 *       {@link PlaybackListener}, la View agisce da <em>Observer</em> del
 *       {@link com.musicmanager.model.playback.PlaybackEngine} e riceve in tempo
 *       reale la modalità attiva, aggiornandosi in modo passivo. La View non
 *       conserva alcun flag di stato: la modalità corrente è detenuta
 *       esclusivamente dal Model (single source of truth).</li>
 * </ul>
 *
 * <p>La dipendenza dalla sola <strong>astrazione</strong> {@link PlaybackListener}
 * (Observer contract del Model) è coerente con il Dependency Inversion Principle
 * e con il precedente {@link com.musicmanager.model.CatalogObserver} già adottato
 * nel progetto. Il Controller continua a dipendere da questa interfaccia (non
 * dall'implementazione grafica concreta), preservando il disaccoppiamento dalla
 * tecnologia di UI e la testabilità in isolamento.</p>
 *
 * @see com.musicmanager.view.PlaybackControlsView
 * @see PlaybackListener
 */
public interface PlaybackView extends PlaybackListener {

    /**
     * Registra l'azione da eseguire quando l'utente seleziona la modalità di
     * riproduzione <strong>Sequenziale</strong>.
     *
     * <p>Al verificarsi dell'evento (click sul pulsante o sulla voce di menu)
     * la View si limita a invocare l'azione fornita: non interpreta né elabora
     * l'evento, demandando ogni decisione al Controller.</p>
     *
     * @param action callback fornita dal Controller; non {@code null}
     */
    void addSequentialModeListener(Runnable action);

    /**
     * Registra l'azione da eseguire quando l'utente seleziona la modalità di
     * riproduzione <strong>Shuffle</strong> (casuale).
     *
     * <p>Come per la modalità sequenziale, al verificarsi dell'evento la View si
     * limita a invocare l'azione fornita, senza interpretarla né conoscere la
     * strategia che verrà applicata dal Controller.</p>
     *
     * @param action callback fornita dal Controller; non {@code null}
     */
    void addShuffleModeListener(Runnable action);

    /**
     * Registra l'azione da eseguire quando l'utente attiva il controllo di
     * modalità <strong>Loop</strong> (US-15).
     *
     * <p>Il controllo Loop è un <em>toggle</em>: a ogni attivazione la View
     * inoltra semplicemente l'evento, mentre la decisione su quale sia il nuovo
     * stato del ciclo (loop coda, loop traccia o disattivazione) spetta
     * interamente al Controller, che la deriva dallo stato corrente del Model.</p>
     *
     * @param action callback fornita dal Controller; non {@code null}
     */
    void addLoopModeListener(Runnable action);
}

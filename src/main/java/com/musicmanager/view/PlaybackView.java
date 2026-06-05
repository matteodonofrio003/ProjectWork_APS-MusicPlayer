package com.musicmanager.view;

/**
 * Astrazione della View dedicata ai controlli di riproduzione (pattern MVC +
 * Dependency Inversion Principle).
 *
 * <p>Espone esclusivamente i punti di aggancio per gli eventi utente relativi
 * alla scelta della modalità di riproduzione. La View inoltra l'evento grezzo
 * al Controller tramite un {@link Runnable} e <strong>non contiene alcuna
 * logica di selezione</strong> né conoscenza delle strategie di riproduzione:
 * in particolare non dipende dal package {@code model.playback}.</p>
 *
 * <p>Facendo dipendere il Controller da questa astrazione (anziché
 * dall'implementazione grafica concreta) si ottiene il disaccoppiamento dalla
 * tecnologia di UI e la possibilità di testare il Controller in isolamento,
 * in coerenza con gli obiettivi architetturali del progetto (Low Coupling,
 * Testabilità Isolata).</p>
 *
 * @see com.musicmanager.view.PlaybackControlsView
 */
public interface PlaybackView {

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
}

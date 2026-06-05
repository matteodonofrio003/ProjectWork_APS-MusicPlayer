package com.musicmanager.model.playback;

/**
 * Interfaccia <em>Observer</em> del pattern Observer (GoF) per gli eventi di
 * riproduzione del {@link PlaybackEngine}, che riveste il ruolo di
 * <em>Subject</em>.
 *
 * <p>Ogni componente interessato a reagire in tempo reale ai cambi di stato
 * della riproduzione implementa questa interfaccia e si registra presso il
 * motore tramite {@link PlaybackEngine#addPlaybackListener(PlaybackListener)}.
 * In coerenza con il Dependency Inversion Principle, gli Observer (tipicamente
 * la View) dipendono da questa <strong>astrazione</strong> del Model e non dalla
 * sua implementazione concreta, esattamente come avviene per
 * {@link com.musicmanager.model.CatalogObserver} nel resto del progetto.</p>
 *
 * <p>Essendo annotata {@link FunctionalInterface}, può essere usata come
 * lambda o method reference.</p>
 *
 * <p><strong>Thread-safety:</strong> la notifica viene emessa dal thread che
 * provoca il cambio di modalità (oggi l'event-thread della UI a seguito del
 * click utente). Le implementazioni che aggiornano una UI devono garantire
 * l'esecuzione sul thread grafico appropriato (es. {@code Platform.runLater}
 * per JavaFX), così da restare robuste anche se in futuro l'evento venisse
 * emesso da un thread di avanzamento automatico (US-08).</p>
 *
 * @see PlaybackEngine
 * @see PlaybackMode
 */
@FunctionalInterface
public interface PlaybackListener {

    /**
     * Invocato dal {@link PlaybackEngine} ogni volta che la modalità di
     * riproduzione attiva cambia, così che gli Observer registrati possano
     * aggiornarsi in tempo reale.
     *
     * @param mode la nuova modalità di riproduzione attiva; mai {@code null}
     */
    void onPlaybackModeChanged(PlaybackMode mode);
}

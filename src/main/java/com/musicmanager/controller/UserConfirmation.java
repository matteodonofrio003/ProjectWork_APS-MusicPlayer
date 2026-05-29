package com.musicmanager.controller;

/**
 * Astrazione del dialogo di conferma per le operazioni distruttive
 * (es. rimozione di una traccia, US-04).
 *
 * <p>Disaccoppia il {@link CatalogController} dalla chiamata statica a
 * {@code JOptionPane}, fornendo un <b>seam</b> iniettabile. Questo permette:</p>
 * <ul>
 *   <li><b>Testabilità:</b> nei test unitari il Controller riceve un mock di
 *       questa interfaccia, evitando di aprire finestre Swing reali (e quindi
 *       {@code HeadlessException} su ambienti CI).</li>
 *   <li><b>Passive View:</b> la decisione di chiedere conferma resta nel
 *       Controller; la modalità con cui la conferma viene presentata all'utente
 *       è delegata a un servizio di UI sostituibile.</li>
 * </ul>
 *
 * <p>Essendo annotata {@link FunctionalInterface}, può essere fornita come
 * lambda (l'implementazione di default basata su {@code JOptionPane} è creata
 * dal Controller).</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-04
 * @see CatalogController
 */
@FunctionalInterface
public interface UserConfirmation {

    /**
     * Chiede all'utente di confermare un'operazione.
     *
     * @param message il messaggio descrittivo dell'operazione da confermare
     * @param title   il titolo del dialogo
     * @return {@code true} se l'utente conferma, {@code false} se annulla
     */
    boolean confirm(String message, String title);
}

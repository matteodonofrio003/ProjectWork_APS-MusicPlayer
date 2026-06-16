package com.musicmanager.controller;

/**
 * Servizio di presentazione dei dialoghi di conferma per operazioni
 * distruttive (es. rimozione di una traccia).
 *
 * <p>Questa interfaccia disaccoppia il controller dalla
 * implementazione concreta del dialogo di conferma (es. un {@code Alert} di
 * JavaFX), fornendo un <em>seam</em> iniettabile. Ciò consente:</p>
 * <ul>
 *   <li><b>Testabilità:</b> nei test unitari il Controller riceve un mock di
 *       questa interfaccia, evitando di aprire finestre di dialogo reali e di
 *       richiedere un toolkit grafico inizializzato su ambienti CI.</li>
 *   <li><b>Passive View:</b> la decisione di chiedere conferma rimane nel
 *       Controller; la modalità con cui presentare il dialogo all'utente è
 *       completamente delegata a un servizio di UI sostituibile.</li>
 *   <li><b>Open/Closed:</b> il Controller resta aperto a nuove implementazioni
 *       (es. dialoghi moderni con JavaFX, finestre di sistema native) senza
 *       dover modificare il proprio codice.</li>
 * </ul>
 *
 * <p>In coerenza con il Dependency Inversion Principle, il Controller dipende
 * da questa <strong>astrazione</strong> e non dalla sua implementazione
 * concreta, analogamente a quanto avviene con {@link com.musicmanager.model.CatalogObserver}
 * nel Model.</p>
 *
 * <p>Essendo annotata {@link FunctionalInterface}, può essere fornita come
 * lambda, method reference o implementazione concreta. L'implementazione è
 * tipicamente fornita dal Controller tramite una finestra di dialogo JavaFX
 * (es. {@code Alert} di tipo {@code CONFIRMATION}).</p>
 *
 * <p><strong>Vincolo MVC:</strong> sebbene questa interfaccia risieda nel
 * package {@code controller}, rappresenta un servizio di UI staccato da
 * specifiche View e utilizzabile da qualsiasi componente Controller che
 * necessiti di richiedere una conferma all'utente.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-04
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

package com.musicmanager.model;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.model.entities.Track;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Adapter che conforma il {@link Catalog} del dominio al contratto
 * {@link ICatalogModel} atteso dal Controller e dalla View.
 *
 * <p>Risolve due incompatibilità strutturali tra il Model concreto e il
 * layer di presentazione, applicando il principio <b>Open/Closed</b>
 * (il {@code Catalog} non viene modificato):</p>
 * <ol>
 *   <li><b>Tipo di ritorno:</b> {@link Catalog#getTracks()} restituisce
 *       {@code List<Track>}; questo adapter lo riespone come
 *       {@code List<Track>}.</li>
 *   <li><b>Pattern Observer:</b> il {@code Catalog} non notifica i
 *       cambiamenti. L'adapter aggiunge la gestione degli
 *       {@link CatalogObserver}, notificandoli quando il catalogo viene
 *       modificato attraverso i suoi metodi delega (es. {@link #addTrack}).</li>
 * </ol>
 *
 * <p><b>Thread-safety:</b> la lista degli observer è una
 * {@link CopyOnWriteArrayList}, sicura per l'iterazione concorrente
 * durante la notifica anche in presenza di registrazioni/de-registrazioni
 * da thread differenti.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — integrazione US-01 (Model) + US-02 (View/Controller)
 * @see ICatalogModel
 * @see Catalog
 * @see CatalogObserver
 */
public class CatalogModelAdapter implements ICatalogModel {

    private static final Logger logger = LoggerFactory.getLogger(CatalogModelAdapter.class);

    /** Il catalogo di dominio incapsulato (adaptee). */
    private final Catalog catalog;

    /** Observer registrati; thread-safe e protetta dai duplicati. */
    private final CopyOnWriteArrayList<CatalogObserver> observers = new CopyOnWriteArrayList<>();

    /**
     * Crea un adapter attorno al {@link Catalog} fornito.
     *
     * @param catalog il catalogo di dominio da adattare; non {@code null}
     * @throws NullPointerException se {@code catalog} è {@code null}
     */
    public CatalogModelAdapter(Catalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
    }

    // =========================================================================
    // ICatalogModel — lettura
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>Converte la {@code List<Track>} del catalogo in una
     * {@code List<Track>} non modificabile. La conversione è una copia
     * difensiva: modifiche successive al catalogo non si riflettono sulla
     * lista già restituita.</p>
     */
    @Override
    public List<Track> getAllTracks() {
        return Collections.unmodifiableList(new ArrayList<Track>(catalog.getTracks()));
    }

    // =========================================================================
    // Metodi delega che mutano lo stato e notificano gli observer
    // =========================================================================

    /**
     * Aggiunge una traccia al catalogo e notifica gli observer registrati.
     *
     * <p>Delega la validazione e la gestione dei duplicati a
     * {@link Catalog#addTrack(String, String, int, String, int)}; la
     * notifica avviene solo se l'inserimento ha avuto successo (in caso di
     * eccezione lo stato non cambia e nessun observer viene notificato).</p>
     *
     * @param title    titolo della traccia
     * @param author   autore/artista della traccia
     * @param duration durata in secondi
     * @param genre    genere musicale
     * @param year     anno di pubblicazione
     * @throws IllegalArgumentException se i dati non sono validi o la
     *                                  traccia è duplicata
     */
    public void addTrack(String title, String author, int duration, String genre, int year) {
        catalog.addTrack(title, author, duration, genre, year);
        logger.debug("Traccia aggiunta al catalogo: \"{}\" — {}", title, author);
        notifyObservers();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega la rimozione al {@link Catalog} incapsulato e propaga il
     * cambiamento agli observer. La notifica avviene <b>solo se</b> la
     * rimozione ha effettivamente mutato lo stato del catalogo (traccia
     * presente): se la traccia non è nel catalogo — o è {@code null} — lo
     * stato resta invariato e nessun observer viene notificato, coerentemente
     * con la semantica di {@link #addTrack}.</p>
     */
    @Override
    public void removeTrack(Track track) {
        if (catalog.removeTrack(track)) {
            logger.debug("Traccia rimossa dal catalogo: \"{}\"", track.getTitle());
            notifyObservers();
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Delega l'aggiornamento dei metadati al {@link Catalog} incapsulato
     * (che valida i nuovi attributi e previene i duplicati) e notifica gli
     * observer con lo snapshot aggiornato.</p>
     */
    @Override
    public void updateTrack(Track oldTrack, String newTitle, String newAuthor, int newDuration, String newGenre, int newYear) {
        catalog.updateTrack(oldTrack, newTitle, newAuthor, newDuration, newGenre, newYear);
        logger.debug("Traccia aggiornata: \"{}\" — {}", newTitle, newAuthor);
        notifyObservers();
    }

    // =========================================================================
    // ICatalogModel — gestione observer
    // =========================================================================

    /**
     * {@inheritDoc}
     */
    @Override
    public void addObserver(CatalogObserver observer) {
        Objects.requireNonNull(observer, "observer must not be null");
        if (observers.addIfAbsent(observer)) {
            logger.debug("Observer registrato: {}", observer.getClass().getSimpleName());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void removeObserver(CatalogObserver observer) {
        Objects.requireNonNull(observer, "observer must not be null");
        if (observers.remove(observer)) {
            logger.debug("Observer de-registrato: {}", observer.getClass().getSimpleName());
        }
    }

    // =========================================================================
    // Notifica interna
    // =========================================================================

    /**
     * Notifica tutti gli observer registrati con lo stato aggiornato del
     * catalogo. Calcola lo snapshot una sola volta e lo condivide tra le
     * notifiche.
     */
    private void notifyObservers() {
        List<Track> snapshot = getAllTracks();
        for (CatalogObserver observer : observers) {
            observer.onCatalogUpdated(snapshot);
        }
    }
}

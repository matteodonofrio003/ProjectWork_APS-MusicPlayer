package com.musicmanager.controller;

import com.musicmanager.model.ICatalogModel;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.TrackCatalogView;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * Controller MVC per il catalogo delle tracce musicali.
 *
 * <p>Questa classe è l'orchestratore centrale del pattern <b>Passive View MVC</b>
 * per la User Story US-02. Le sue responsabilità sono:</p>
 * <ol>
 *   <li><b>Binding:</b> collega l'istanza del Model ({@link ICatalogModel})
 *       all'istanza della View ({@link TrackCatalogView})</li>
 *   <li><b>Observer registration:</b> registra la View come observer del
 *       Model al momento della costruzione, garantendo aggiornamenti
 *       reattivi automatici</li>
 *   <li><b>Data flow:</b> tramite {@link #loadCatalog()} richiede i dati
 *       al Model e li inoltra esplicitamente alla View</li>
 *   <li><b>Lifecycle:</b> tramite {@link #dispose()} de-registra la View
 *       dal Model per evitare memory leak</li>
 * </ol>
 *
 * <p><b>Invariante:</b> la View non ha mai accesso diretto al Model.
 * Tutto il traffico dati transita attraverso questo Controller.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see ICatalogModel
 * @see TrackCatalogView
 */
public class CatalogController {

    private static final Logger logger = LoggerFactory.getLogger(CatalogController.class);

    /** Il Model del catalogo tracce. */
    private final ICatalogModel model;

    /** La View Passive del catalogo tracce. */
    private final TrackCatalogView view;

    /**
     * Crea un nuovo {@code CatalogController} e registra la View come
     * observer del Model.
     *
     * <p>Al termine della costruzione, la View riceverà automaticamente
     * le notifiche di aggiornamento del catalogo emesse dal Model.</p>
     *
     * @param model il Model del catalogo; non deve essere {@code null}
     * @param view  la View del catalogo; non deve essere {@code null}
     * @throws NullPointerException se {@code model} o {@code view} sono {@code null}
     */
    public CatalogController(ICatalogModel model, TrackCatalogView view) {
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.view = Objects.requireNonNull(view, "view must not be null");

        this.model.addObserver(this.view);

        // Ascolta le modifiche direttamente in linea dalla tabella (T3.1)
        this.view.setTrackEditListener((oldTrack, newTitle, newAuthor, newDuration, newGenre, newYear) -> {
            try {
                this.model.updateTrack(oldTrack, newTitle, newAuthor, newDuration, newGenre, newYear);
            } catch (IllegalArgumentException ex) {
                javax.swing.JOptionPane.showMessageDialog(this.view, ex.getMessage(), "Errore Modifica", javax.swing.JOptionPane.ERROR_MESSAGE);
                // In caso di errore, re-invia l'ultimo snapshot valido alla view per annullare la modifica grafica
                this.loadCatalog();
            }
        });

        logger.info("CatalogController inizializzato — View registrata come observer del Model");
    }

    /**
     * Carica l'intero catalogo dal Model e lo inoltra alla View
     * per la visualizzazione.
     *
     * <p>Questo metodo esegue un <b>pull esplicito</b> dei dati:
     * interroga il Model tramite {@link ICatalogModel#getAllTracks()}
     * e passa il risultato alla View tramite
     * {@link TrackCatalogView#displayTracks(List)}.</p>
     *
     * <p>È tipicamente invocato all'avvio dell'applicazione o quando
     * l'utente richiede un refresh manuale del catalogo.</p>
     */
    public void loadCatalog() {
        logger.debug("Caricamento catalogo tracce dal Model...");

        List<Track> tracks = model.getAllTracks();
        view.displayTracks(tracks);

        logger.info("Catalogo caricato — {} tracce inviate alla View", tracks.size());
    }

    /**
     * De-registra la View dal Model e rilascia le risorse.
     *
     * <p>Questo metodo deve essere chiamato quando il Controller non è
     * più necessario (es. alla chiusura della finestra o durante il
     * teardown dell'applicazione), per evitare <b>memory leak</b>
     * causati da riferimenti pendenti nell'elenco degli observer
     * del Model.</p>
     */
    public void dispose() {
        model.removeObserver(view);
        logger.info("CatalogController disposed — View de-registrata dal Model");
    }
}

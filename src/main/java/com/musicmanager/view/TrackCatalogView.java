package com.musicmanager.view;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pannello Swing per la visualizzazione tabellare del catalogo delle tracce.
 *
 * <p>Implementa il pattern <b>Passive View</b>: questa classe non mantiene
 * alcuno stato interno relativo ai dati di dominio, non contiene logica di
 * business e non ha alcun riferimento diretto al Model. L'unica
 * responsabilità è la renderizzazione dei dati ricevuti dal Controller
 * tramite il metodo {@link #displayTracks(List)}.</p>
 *
 * <p>Implementa inoltre {@link CatalogObserver} per ricevere notifiche
 * reattive dal Model (tramite il pattern Observer). La notifica viene
 * sempre instradata sull'<b>Event Dispatch Thread</b> (EDT) tramite
 * {@link SwingUtilities#invokeLater(Runnable)} per garantire la
 * thread-safety dell'aggiornamento della UI.</p>
 *
 * <p><b>Flusso dati:</b></p>
 * <pre>
 *   ICatalogModel ──notify──▶ CatalogObserver.onCatalogUpdated()
 *                                      │
 *                                      ▼
 *                           TrackCatalogView.displayTracks()
 *                                      │
 *                                      ▼
 *                           TrackTableModel.setTracks() → fireTableDataChanged()
 * </pre>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see CatalogObserver
 * @see TrackTableModel
 */
public class TrackCatalogView extends JPanel implements CatalogObserver {

    private static final long serialVersionUID = 1L;

    private static final Logger logger = LoggerFactory.getLogger(TrackCatalogView.class);

    /** Il table model che gestisce i dati della tabella. */
    private final TrackTableModel tableModel;

    /** La tabella Swing per la visualizzazione delle tracce. */
    private final JTable trackTable;

    /**
     * Crea un nuovo pannello catalogo con una {@code JTable} vuota
     * configurata per la visualizzazione delle tracce.
     */
    public TrackCatalogView() {
        this.tableModel = new TrackTableModel();
        this.trackTable = new JTable(tableModel);

        initializeUI();

        logger.debug("TrackCatalogView inizializzata");
    }

    // =========================================================================
    // API pubblica (invocata dal Controller)
    // =========================================================================

    /**
     * Aggiorna la tabella con la lista di tracce fornita.
     *
     * <p>Questo è l'<b>unico punto di ingresso</b> per i dati verso questa
     * View. Il metodo delega interamente al {@link TrackTableModel} la
     * sostituzione del dataset e il refresh della {@code JTable}.</p>
     *
     * <p><b>Thread-safety:</b> questo metodo deve essere invocato
     * dall'EDT. Se chiamato da un altro thread, usare
     * {@link SwingUtilities#invokeLater(Runnable)}.</p>
     *
     * @param tracks la lista di tracce da visualizzare; se {@code null}
     *               la tabella verrà svuotata
     */
    public void displayTracks(List<Track> tracks) {
        tableModel.setTracks(tracks);
        logger.debug("Tabella aggiornata con {} tracce",
                tracks == null ? 0 : tracks.size());
    }

    /**
     * Restituisce il {@link TrackTableModel} sottostante.
     *
     * <p>Utile per i test e per eventuali componenti che necessitano
     * di accedere al modello dati della tabella.</p>
     *
     * @return il table model, mai {@code null}
     */
    public TrackTableModel getTableModel() {
        return tableModel;
    }

    /**
     * Restituisce il componente {@link JTable} sottostante.
     *
     * <p>Utile per i test e per eventuali customizzazioni esterne
     * (es. aggiunta di listener di selezione).</p>
     *
     * @return la JTable, mai {@code null}
     */
    public JTable getTrackTable() {
        return trackTable;
    }

    /**
     * Consente al Controller di registrarsi per gli eventi di modifica in linea
     * delle tracce dalla tabella.
     */
    public void setTrackEditListener(TrackEditListener listener) {
        tableModel.setTrackEditListener(listener);
    }

    // =========================================================================
    // CatalogObserver
    // =========================================================================

    /**
     * {@inheritDoc}
     *
     * <p>Riceve la notifica dal Model e delega a {@link #displayTracks(List)}.
     * L'aggiornamento viene sempre schedulato sull'EDT tramite
     * {@link SwingUtilities#invokeLater(Runnable)} per garantire la
     * thread-safety, poiché il Model potrebbe notificare da un thread
     * in background.</p>
     *
     * @param tracks la lista aggiornata delle tracce
     */
    @Override
    public void onCatalogUpdated(List<Track> tracks) {
        SwingUtilities.invokeLater(() -> displayTracks(tracks));
    }

    // =========================================================================
    // Inizializzazione UI
    // =========================================================================

    /**
     * Configura il layout del pannello e aggiunge la {@code JTable}
     * all'interno di un {@link JScrollPane}.
     */
    private void initializeUI() {
        setLayout(new BorderLayout());

        trackTable.setFillsViewportHeight(true);
        trackTable.setAutoCreateRowSorter(true);
        trackTable.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(trackTable);
        add(scrollPane, BorderLayout.CENTER);
    }
}

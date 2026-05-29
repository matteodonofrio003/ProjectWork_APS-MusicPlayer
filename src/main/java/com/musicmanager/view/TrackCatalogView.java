package com.musicmanager.view;

import com.musicmanager.model.CatalogObserver;
import com.musicmanager.model.entities.Track;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ListSelectionEvent;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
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
     * Pulsante per la rimozione della traccia selezionata (US-04).
     * Disabilitato finché non è selezionata una riga valida nella tabella.
     */
    private final JButton btnRemove;

    /**
     * Crea un nuovo pannello catalogo con una {@code JTable} vuota
     * configurata per la visualizzazione delle tracce.
     */
    public TrackCatalogView() {
        this.tableModel = new TrackTableModel();
        this.trackTable = new JTable(tableModel);
        this.btnRemove = new JButton("Rimuovi Traccia");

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
     * Registra il listener che il Controller userà per intercettare il click
     * sul pulsante "Rimuovi Traccia".
     *
     * <p>Coerentemente con il pattern <b>Passive View</b>, la View si limita a
     * inoltrare l'evento: non decide <i>cosa</i> fare al click (conferma,
     * rimozione dal Model), responsabilità che resta interamente al
     * Controller.</p>
     *
     * @param listener il listener da notificare al click; non {@code null}
     */
    public void addRemoveTrackListener(ActionListener listener) {
        btnRemove.addActionListener(listener);
    }

    /**
     * Consente al Controller di registrarsi per gli eventi di modifica in linea
     * delle tracce dalla tabella (T3.1).
     *
     * @param listener il listener da notificare alla modifica di una cella
     */
    public void setTrackEditListener(TrackEditListener listener) {
        tableModel.setTrackEditListener(listener);
    }

    /**
     * Restituisce la traccia associata alla riga attualmente selezionata
     * nella tabella, oppure {@code null} se nessuna riga è selezionata.
     *
     * <p>L'indice di riga della <i>view</i> viene convertito nell'indice del
     * <i>model</i> tramite {@link JTable#convertRowIndexToModel(int)}, così da
     * restituire la traccia corretta anche quando la tabella è ordinata dal
     * {@code RowSorter}. La traccia viene letta dal {@link TrackTableModel}:
     * la View non mantiene né duplica alcuno stato di dominio.</p>
     *
     * @return la {@link Track} selezionata, o {@code null} se non c'è
     *         selezione
     */
    public Track getSelectedTrack() {
        int viewRow = trackTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = trackTable.convertRowIndexToModel(viewRow);
        return tableModel.getTrackAt(modelRow);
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
        trackTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(trackTable);
        add(scrollPane, BorderLayout.CENTER);

        // Barra azioni in basso con il pulsante di rimozione, disabilitato di
        // default: si abilita solo quando l'utente seleziona una riga valida.
        btnRemove.setEnabled(false);
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actionBar.add(btnRemove);
        add(actionBar, BorderLayout.SOUTH);

        // L'abilitazione del pulsante segue lo stato di selezione della tabella.
        trackTable.getSelectionModel().addListSelectionListener(this::onSelectionChanged);
    }

    /**
     * Aggiorna lo stato del pulsante di rimozione in base alla selezione
     * corrente: abilitato se e solo se esiste una riga selezionata.
     *
     * <p>Quando il dataset viene sostituito (es. dopo una rimozione) la
     * selezione si azzera e questo handler disabilita nuovamente il pulsante.</p>
     *
     * @param event l'evento di cambio selezione
     */
    private void onSelectionChanged(ListSelectionEvent event) {
        if (!event.getValueIsAdjusting()) {
            btnRemove.setEnabled(trackTable.getSelectedRow() >= 0);
        }
    }
}

package com.musicmanager;

import com.musicmanager.controller.CatalogController;
import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.shared.Constants;
import com.musicmanager.view.TrackCatalogView;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Entry point dell'applicazione <b>Music Playlist Manager</b>.
 *
 * <p>Funge da <b>Composition Root</b>: è l'unico luogo in cui le
 * dipendenze concrete vengono istanziate e cablate insieme. Costruisce la
 * catena MVC:</p>
 * <pre>
 *   Catalog (dominio)
 *      └─▶ CatalogModelAdapter (ICatalogModel + Observer)
 *               └─▶ CatalogController ──registra──▶ TrackCatalogView (Observer)
 * </pre>
 *
 * <p>Tutta la costruzione e l'avvio della UI Swing avvengono sull'<b>Event
 * Dispatch Thread</b> tramite {@link SwingUtilities#invokeLater(Runnable)},
 * come richiesto dalle linee guida di thread-safety di Swing.</p>
 *
 * @version 1.0.0
 * @since Sprint 1 — integrazione US-01 (Model) + US-02 (View/Controller)
 */
public final class MusicPlaylistManager {

    private static final Logger logger = LoggerFactory.getLogger(MusicPlaylistManager.class);

    /**
     * Classe entry point non istanziabile.
     *
     * @throws AssertionError sempre
     */
    private MusicPlaylistManager() {
        throw new AssertionError("Entry point class must not be instantiated");
    }

    /**
     * Avvia l'applicazione schedulando l'inizializzazione sull'EDT.
     *
     * @param args argomenti da linea di comando (non utilizzati)
     */
    public static void main(String[] args) {
        logger.info("Avvio {} v{}", Constants.APP_NAME, Constants.APP_VERSION);
        SwingUtilities.invokeLater(MusicPlaylistManager::initializeApplication);
    }

    /**
     * Inizializza e cabla i componenti MVC, popola alcuni dati dimostrativi
     * e mostra la finestra principale. Eseguito sull'EDT.
     */
    private static void initializeApplication() {
        // --- Composition Root: istanziazione e wiring delle dipendenze ---
        Catalog catalog = new Catalog();
        CatalogModelAdapter model = new CatalogModelAdapter(catalog);
        TrackCatalogView view = new TrackCatalogView();
        CatalogController controller = new CatalogController(model, view);

        // Dati dimostrativi iniziali (la View viene notificata via Observer).
        seedDemoData(model);

        // Pull esplicito iniziale del catalogo verso la View.
        controller.loadCatalog();

        // --- Costruzione e visualizzazione della finestra principale ---
        JFrame frame = new JFrame(Constants.WINDOW_TITLE);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(view);
        frame.setSize(Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        logger.info("Interfaccia avviata correttamente");
    }

    /**
     * Inserisce alcune tracce di esempio nel Model per dimostrare il flusso
     * end-to-end (Model → Observer → View).
     *
     * @param model il Model su cui aggiungere le tracce dimostrative
     */
    private static void seedDemoData(CatalogModelAdapter model) {
        model.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        model.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
        model.addTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991);
    }
}

package com.musicmanager;

import com.musicmanager.controller.Bootstrapper;
import com.musicmanager.shared.Constants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;

/**
 * Entry point pubblico dell'applicazione <b>Music Playlist Manager</b>
 * (classe {@code mainClass} dichiarata nel {@code pom.xml}).
 *
 * <p>È un launcher sottile: delega l'intero assemblaggio dei componenti al
 * {@link Bootstrapper}, che funge da <b>Composition Root</b> e Controller
 * coordinatore. Costruisce la catena MVC unificata:</p>
 * <pre>
 *   Catalog (dominio)
 *      └─▶ CatalogModelAdapter (ICatalogModel + Observer)
 *               ├─▶ CatalogController ──registra──▶ TrackCatalogView (tabella)
 *               └─▶ AddTrackHandler  ──input form──▶ MainFrame (form di inserimento)
 * </pre>
 *
 * <p>Tutto l'avvio avviene sull'<b>Event Dispatch Thread</b> tramite
 * {@link SwingUtilities#invokeLater(Runnable)}, come richiesto dalle linee
 * guida di thread-safety di Swing.</p>
 *
 * @version 1.1.0
 * @since Sprint 1 — integrazione US-01 + US-02 + T1.3
 * @see Bootstrapper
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
     * Avvia l'applicazione schedulando l'assemblaggio della UI sull'EDT.
     *
     * @param args argomenti da linea di comando (non utilizzati)
     */
    public static void main(String[] args) {
        logger.info("Avvio {} v{}", Constants.APP_NAME, Constants.APP_VERSION);
        SwingUtilities.invokeLater(() -> new Bootstrapper().start());
    }
}

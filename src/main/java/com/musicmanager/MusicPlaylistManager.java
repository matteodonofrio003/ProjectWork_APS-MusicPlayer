package com.musicmanager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.musicmanager.controller.Bootstrapper;
import com.musicmanager.shared.Constants;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Entry point pubblico dell'applicazione <b>Music Playlist Manager</b>
 * (classe {@code mainClass} dichiarata nel {@code pom.xml}).
 *
 * <p>È un launcher sottile che estende {@link javafx.application.Application}.
 * Delega l'intero assemblaggio dei componenti al {@link Bootstrapper}, che funge
 * da <b>Composition Root</b> e Controller coordinatore.</p>
 *
 * @version 2.0.0
 * @since Sprint 1 — integrazione US-01 + US-02 + T1.3 (JavaFX conversion)
 * @see Bootstrapper
 */
public final class MusicPlaylistManager extends Application {

    private static final Logger logger = LoggerFactory.getLogger(MusicPlaylistManager.class);

    /**
     * Punto d'ingresso statico per l'applicazione (richiesto per eseguire
     * l'applicazione da IDE che non supportano Application.launch()).
     *
     * @param args argomenti da linea di comando (non utilizzati)
     */
    public static void main(String[] args) {
        logger.info("Avvio {} v{}", Constants.APP_NAME, Constants.APP_VERSION);
        launch(args);
    }

    /**
     * Metodo lifecycle di JavaFX invocato quando l'applicazione è pronta.
     * Delega l'assemblaggio della UI al Bootstrapper.
     *
     * @param primaryStage lo stage principale dell'applicazione
     * @throws Exception in caso di errori
     */
    @Override
    public void start(Stage primaryStage) throws Exception {
        new Bootstrapper().start(primaryStage);
    }
}

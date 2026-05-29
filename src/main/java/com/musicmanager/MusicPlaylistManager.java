package com.musicmanager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.musicmanager.shared.Constants;

/**
 * Classe entry point dell'applicazione Music Playlist Manager.
 */
public class MusicPlaylistManager {
    
    private static final Logger logger = LoggerFactory.getLogger(MusicPlaylistManager.class);

    public static void main(String[] args) {
        logger.info("Starting {} v{}", Constants.APP_NAME, Constants.APP_VERSION);
        logger.info("Authors: {}", Constants.APP_AUTHOR);
        
        try {
            initializeApplication();
            logger.info("Application initialized successfully");
        } catch (Exception e) {
            logger.error("Failed to initialize application", e);
            System.exit(Constants.ERROR_CODE_INTERNAL_ERROR);
        }
    }

    private static void initializeApplication() {
        // TODO: Implementare inizializzazione dell'applicazione
        logger.info("Application is ready to start");
    }
}

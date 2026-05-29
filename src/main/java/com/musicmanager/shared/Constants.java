package com.musicmanager.shared;

/**
 * Classe di costanti globali per l'applicazione Music Playlist Manager.
 * Contiene tutte le costanti utilizzate nel progetto.
 */
public final class Constants {

    private Constants() {
        // Classe utility - non istanziabile
        throw new AssertionError("Cannot instantiate utility class");
    }

    // ============== Configurazione Applicazione ==============
    public static final String APP_NAME = "Music Playlist Manager";
    public static final String APP_VERSION = "1.0.0";
    public static final String APP_AUTHOR = "Matteo D'Onofrio, Benedetta Lucia Dello Russo, Luigi Cocco, Andrea Di Lieto";

    // ============== Configurazione UI ==============
    public static final int WINDOW_WIDTH = 1200;
    public static final int WINDOW_HEIGHT = 800;
    public static final String WINDOW_TITLE = APP_NAME + " v" + APP_VERSION;
    
    // ============== Configurazione Audio ==============
    public static final int SAMPLE_RATE = 44100;
    public static final int BUFFER_SIZE = 2048;
    public static final float DEFAULT_VOLUME = 0.8f;
    public static final float MIN_VOLUME = 0.0f;
    public static final float MAX_VOLUME = 1.0f;

    // ============== Configurazione Playlist ==============
    public static final int MAX_PLAYLIST_SIZE = 1000;
    public static final int MIN_PLAYLIST_SIZE = 0;
    public static final String DEFAULT_PLAYLIST_NAME = "Default Playlist";
    
    // ============== Formato File Supportati ==============
    public static final String[] SUPPORTED_AUDIO_FORMATS = {
        ".mp3", ".wav", ".flac", ".ogg", ".m4a", ".aac"
    };
    
    public static final String[] SUPPORTED_PLAYLIST_FORMATS = {
        ".m3u", ".m3u8", ".pls", ".txt"
    };

    // ============== Path di Default ==============
    public static final String USER_HOME = System.getProperty("user.home");
    public static final String APP_DATA_DIR = USER_HOME + "/.musicmanager";
    public static final String PLAYLISTS_DIR = APP_DATA_DIR + "/playlists";
    public static final String CONFIG_DIR = APP_DATA_DIR + "/config";
    public static final String LOG_DIR = APP_DATA_DIR + "/logs";

    // ============== Configurazione Log ==============
    public static final String LOG_LEVEL = "INFO";
    public static final String LOG_FILE_NAME = "music-playlist-manager.log";

    // ============== Timeout (in millisecondi) ==============
    public static final long FILE_OPERATION_TIMEOUT = 30000; // 30 secondi
    public static final long NETWORK_TIMEOUT = 15000; // 15 secondi
    public static final long PLAYBACK_UPDATE_INTERVAL = 100; // 100ms

    // ============== Messaggi ==============
    public static final String MSG_ERROR_LOADING_FILE = "Errore nel caricamento del file";
    public static final String MSG_ERROR_SAVING_FILE = "Errore nel salvataggio del file";
    public static final String MSG_INVALID_AUDIO_FORMAT = "Formato audio non supportato";
    public static final String MSG_PLAYLIST_EMPTY = "La playlist è vuota";
    public static final String MSG_PLAYBACK_ERROR = "Errore durante la riproduzione";

    // ============== Codici Errore ==============
    public static final int ERROR_CODE_FILE_NOT_FOUND = 1001;
    public static final int ERROR_CODE_INVALID_FORMAT = 1002;
    public static final int ERROR_CODE_PLAYBACK_ERROR = 1003;
    public static final int ERROR_CODE_NETWORK_ERROR = 1004;
    public static final int ERROR_CODE_INTERNAL_ERROR = 1005;
}

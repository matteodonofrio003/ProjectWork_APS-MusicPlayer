package com.musicmanager.model.entities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Rappresenta la traccia musicale reale, caricando in memoria i dati pesanti
 * (es. file audio) come previsto dal pattern Proxy.
 */
public class RealTrack extends TrackBase {

    private static final Logger logger = LoggerFactory.getLogger(RealTrack.class);

    private byte[] audioData;

    public RealTrack(String title, String author, int duration, String genre, int year) {
        super(title, author, duration, genre, year);
        loadAudioFromDisk();
    }

    private void loadAudioFromDisk() {
        // Simula il caricamento di un file multimediale pesante
        logger.debug("Caricamento in memoria del file audio per la traccia: {}", getTitle());
        this.audioData = new byte[1024 * 1024 * 5]; // Simula 5MB di dati audio
    }

    @Override
    public void play() {
        logger.debug("In riproduzione la traccia reale: {} - {}", getTitle(), getAuthor());
    }

    public byte[] getAudioData() {
        return audioData;
    }
}

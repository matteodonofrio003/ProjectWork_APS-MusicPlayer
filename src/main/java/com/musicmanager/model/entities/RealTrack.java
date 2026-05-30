package com.musicmanager.model.entities;

/**
 * Rappresenta la traccia musicale reale, caricando in memoria i dati pesanti
 * (es. file audio) come previsto dal pattern Proxy.
 */
public class RealTrack extends TrackBase {
    private byte[] audioData;

    public RealTrack(String title, String author, int duration, String genre, int year) {
        super(title, author, duration, genre, year);
        loadAudioFromDisk();
    }

    private void loadAudioFromDisk() {
        // Simula il caricamento di un file multimediale pesante
        System.out.println("Caricamento in memoria del file audio per la traccia: " + getTitle());
        this.audioData = new byte[1024 * 1024 * 5]; // Simula 5MB di dati audio
    }

    @Override
    public void play() {
        System.out.println("In riproduzione la traccia reale: " + getTitle() + " - " + getAuthor());
    }

    public byte[] getAudioData() {
        return audioData;
    }
}

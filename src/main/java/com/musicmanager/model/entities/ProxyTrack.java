package com.musicmanager.model.entities;

/**
 * Proxy per l'entità Track.
 * Ritarda il caricamento della traccia reale (RealTrack) fino al momento in cui
 * non è strettamente necessario (es. l'invocazione del metodo play),
 * ottimizzando il consumo di memoria.
 */
public class ProxyTrack extends TrackBase {
    private RealTrack realTrack;
    private final String textFilePath;

    public ProxyTrack(String title, String author, int duration, String genre, int year, String textFilePath) {
        super(title, author, duration, genre, year);
        this.textFilePath = textFilePath;
    }

    @Override
    public void play() {
        if (realTrack == null) {
            // Istanziazione pigra (lazy initialization) dell'oggetto reale
            realTrack = new RealTrack(getTitle(), getAuthor(), getDuration(), getGenre(), getYear());
        }
        realTrack.play();
    }

    @Override
    protected void onMetadataUpdated() {
        // Se i metadati sono cambiati, la traccia reale precedentemente istanziata
        // contiene dati obsoleti. Invalidandola forziamo una nuova lazily instantiation
        // al prossimo play(), garantendo la coerenza del pattern Proxy.
        this.realTrack = null;
    }

    public String getTextFilePath() {
        return textFilePath;
    }
}

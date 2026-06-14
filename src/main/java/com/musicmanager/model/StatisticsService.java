package com.musicmanager.model;

import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * Servizio di dominio responsabile per l'estrazione delle statistiche
 * e aggregazioni sui dati musicali, come la Top N delle tracce o delle
 * playlist.
 * Agisce inoltre da Subject/Observer: si registra ai cambiamenti del modello
 * (riproduzioni completate, aggiunta di tracce) e notifica i propri observer
 * (la UI) quando c'è un aggiornamento alle statistiche.
 */
public class StatisticsService implements PlaybackObserver, CatalogObserver {

    private final CatalogModelAdapter modelAdapter;
    private final CopyOnWriteArrayList<StatisticsObserver> observers = new CopyOnWriteArrayList<>();

    /**
     * Costruisce il servizio di statistiche collegato al modello del catalogo.
     * 
     * @param modelAdapter l'adattatore del catalogo e playlist
     */
    public StatisticsService(CatalogModelAdapter modelAdapter) {
        this.modelAdapter = Objects.requireNonNull(modelAdapter, "CatalogModelAdapter non può essere null");

        // Si registra agli eventi del catalogo e della riproduzione
        this.modelAdapter.addObserver(this);
        this.modelAdapter.getPlaybackContext().addObserver(this);
    }

    /**
     * Registra un observer interessato agli aggiornamenti delle statistiche.
     * 
     * @param observer l'observer da aggiungere
     */
    public void addObserver(StatisticsObserver observer) {
        if (observer != null) {
            observers.addIfAbsent(observer);
        }
    }

    /**
     * Rimuove un observer precedentemente registrato.
     * 
     * @param observer l'observer da rimuovere
     */
    public void removeObserver(StatisticsObserver observer) {
        if (observer != null) {
            observers.remove(observer);
        }
    }

    /**
     * Notifica tutti gli observer registrati che c'è stato un aggiornamento.
     */
    private void notifyStatisticsObservers() {
        for (StatisticsObserver obs : observers) {
            obs.onStatisticsChanged();
        }
    }

    /**
     * Estrae i brani più riprodotti basandosi su una soglia statistica dinamica.
     * Vengono selezionati gli elementi il cui conteggio di riproduzione è maggiore
     * di μ + σ.
     *
     * @return la lista dei brani "top"
     */
    public List<Track> getTopTracks() {
        return computeTop(modelAdapter.getAllTracks(), Track::getPlayCount);
    }

    /**
     * Estrae le playlist più riprodotte basandosi su una soglia statistica
     * dinamica.
     * Vengono selezionati gli elementi il cui conteggio di riproduzione è maggiore
     * di μ + σ.
     *
     * @return la lista delle playlist "top"
     */
    public List<Playlist> getTopPlaylists() {
        List<Playlist> allPlaylists = modelAdapter.getAllPlaylistNames().stream()
                .map(modelAdapter::getPlaylistByName)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        return computeTop(allPlaylists, Playlist::getPlayCount);
    }

    /**
     * Estrae gli elementi "top" di una collezione in base al loro conteggio di
     * riproduzione, applicando una soglia statistica dinamica (μ + σ).
     *
     * <p>Implementazione generica condivisa da {@link #getTopTracks()} e
     * {@link #getTopPlaylists()} (principio DRY): la logica di calcolo di media,
     * deviazione standard, soglia, ordinamento e fallback è identica per le
     * tracce e per le playlist e differisce unicamente per il modo in cui si
     * legge il conteggio di riproduzione, qui parametrizzato tramite
     * {@code playCount}.</p>
     *
     * <p>Strategia di selezione (invariata rispetto alla versione precedente):</p>
     * <ol>
     *   <li>elementi con conteggio strettamente maggiore di μ + σ;</li>
     *   <li>se vuota, i (fino a) 3 elementi più riprodotti con conteggio &gt; 0;</li>
     *   <li>se ancora vuota, i (fino a) 3 elementi più riprodotti in assoluto.</li>
     * </ol>
     *
     * @param items     gli elementi su cui calcolare la classifica
     * @param playCount funzione che estrae il conteggio di riproduzione di un elemento
     * @param <T>       il tipo degli elementi (traccia o playlist)
     * @return la lista degli elementi "top" ordinati per conteggio decrescente
     */
    private static <T> List<T> computeTop(List<T> items, ToIntFunction<T> playCount) {
        double mean = items.stream()
                .mapToInt(playCount)
                .average()
                .orElse(0.0);

        double variance = items.stream()
                .mapToDouble(t -> Math.pow(playCount.applyAsInt(t) - mean, 2))
                .average()
                .orElse(0.0);
        double threshold = mean + Math.sqrt(variance);

        Comparator<T> byPlayCountDesc = Comparator.comparingInt(playCount).reversed();

        List<T> top = items.stream()
                .filter(t -> playCount.applyAsInt(t) > threshold)
                .sorted(byPlayCountDesc)
                .collect(Collectors.toList());

        if (!top.isEmpty()) {
            return top;
        }

        List<T> fallback = items.stream()
                .filter(t -> playCount.applyAsInt(t) > 0)
                .sorted(byPlayCountDesc)
                .limit(3)
                .collect(Collectors.toList());
        if (!fallback.isEmpty()) {
            return fallback;
        }

        return items.stream()
                .sorted(byPlayCountDesc)
                .limit(3)
                .collect(Collectors.toList());
    }

    // --- Implementazione di PlaybackObserver ---

    @Override
    public void update(Track track, int time) {
        // Ignorato: gli aggiornamenti secondo per secondo non cambiano le statistiche
        // top N
    }

    @Override
    public void onTrackCompleted(Track track) {
        // Una traccia ha completato l'ascolto, i playCount sono cambiati
        notifyStatisticsObservers();
    }

    @Override
    public void onPlaylistPlayed(Playlist playlist) {
        // Una playlist è stata riprodotta, il suo playCount è aumentato
        notifyStatisticsObservers();
    }

    // --- Implementazione di CatalogObserver ---

    @Override
    public void onCatalogUpdated(List<Track> snapshot) {
        // Una traccia è stata rimossa, aggiunta o aggiornata. Potrebbe influenzare la
        // top N.
        notifyStatisticsObservers();
    }
}

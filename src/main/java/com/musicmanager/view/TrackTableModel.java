package com.musicmanager.view;

import com.musicmanager.model.entities.Track;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * {@link javax.swing.table.TableModel} personalizzato e di sola lettura
 * per la visualizzazione delle tracce musicali in una {@code JTable}.
 *
 * <p>
 * Questa classe gestisce il dataset delle tracce come una lista
 * immutabile interna, aggiornata in blocco dal Controller tramite
 * {@link #setTracks(List)}. Ogni cella è read-only
 * ({@link #isCellEditable(int, int)} restituisce sempre {@code false}).
 * </p>
 *
 * <p>
 * La durata viene formattata nel formato {@code mm:ss} nella cella
 * corrispondente, mantenendo la logica di presentazione all'interno
 * del TableModel e fuori dalla View.
 * </p>
 *
 * @version 1.0.0
 * @since Sprint 1 — US-02
 * @see TrackTableConstants
 */
public class TrackTableModel extends AbstractTableModel {

    private static final long serialVersionUID = 1L;

    /** Numero di secondi in un minuto, usato per la formattazione della durata. */
    private static final int SECONDS_PER_MINUTE = 60;

    /** Formato stringa per la durata in mm:ss. */
    private static final String DURATION_FORMAT = "%d:%02d";

    /** Dataset corrente delle tracce — mai {@code null}. */
    private List<Track> tracks;

    private TrackEditListener editListener;

    /**
     * Crea un nuovo {@code TrackTableModel} con un dataset vuoto.
     */
    public TrackTableModel() {
        this.tracks = Collections.emptyList();
    }

    public void setTrackEditListener(TrackEditListener listener) {
        this.editListener = listener;
    }

    /**
     * Sostituisce l'intero dataset delle tracce e notifica la {@code JTable}
     * perché si aggiorni.
     *
     * <p>
     * Viene effettuata una copia difensiva della lista ricevuta
     * per garantire l'immutabilità interna.
     * </p>
     *
     * @param tracks la nuova lista di tracce; se {@code null} viene
     *               trattata come lista vuota
     */
    public void setTracks(List<Track> tracks) {
        this.tracks = (tracks == null)
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(tracks));
        fireTableDataChanged();
    }

    /**
     * Restituisce la traccia alla riga specificata.
     *
     * @param rowIndex l'indice di riga (0-based)
     * @return la {@link Track} corrispondente
     * @throws IndexOutOfBoundsException se {@code rowIndex} è fuori range
     */
    public Track getTrackAt(int rowIndex) {
        return tracks.get(rowIndex);
    }

    // =========================================================================
    // Implementazione AbstractTableModel
    // =========================================================================

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return tracks.size();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnCount() {
        return TrackTableConstants.COLUMN_COUNT;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(int column) {
        return TrackTableConstants.COLUMN_NAMES[column];
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * Restituisce il tipo di classe appropriato per ciascuna colonna,
     * consentendo alla {@code JTable} di applicare renderer e comparator
     * corretti.
     * </p>
     */
    @Override
    public Class<?> getColumnClass(int columnIndex) {
        return switch (columnIndex) {
            case TrackTableConstants.COL_INDEX_TITLE,
                    TrackTableConstants.COL_INDEX_ARTIST,
                    TrackTableConstants.COL_INDEX_DURATION,
                    TrackTableConstants.COL_INDEX_GENRE ->
                String.class;
            case TrackTableConstants.COL_INDEX_YEAR -> Integer.class;
            default -> Object.class;
        };
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * La tabella ora è modificabile per permettere l'aggiornamento dei metadati
     * (T3.1).
     * </p>
     */
    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return true;
    }

    @Override
    public void setValueAt(Object aValue, int rowIndex, int columnIndex) {
        if (editListener == null || aValue == null)
            return;
        Track track = tracks.get(rowIndex);

        String title = track.getTitle();
        String author = track.getAuthor();
        int duration = track.getDuration();
        String genre = track.getGenre();
        int year = track.getYear();

        try {
            String val = aValue.toString().trim();
            switch (columnIndex) {
                case TrackTableConstants.COL_INDEX_TITLE -> title = val;
                case TrackTableConstants.COL_INDEX_ARTIST -> author = val;
                case TrackTableConstants.COL_INDEX_DURATION -> duration = parseDuration(val, duration);
                case TrackTableConstants.COL_INDEX_GENRE -> genre = val;
                case TrackTableConstants.COL_INDEX_YEAR -> year = Integer.parseInt(val);
            }
            editListener.onTrackEdited(track, title, author, duration, genre, year);
        } catch (Exception ex) {
            // Se l'input non è valido (es. testo in un campo numerico), non viene
            // scatenato alcun evento e la tabella ripristinerà il valore precedente
            // al prossimo repaint (o notifyObservers).
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>
     * La durata viene formattata automaticamente nel formato {@code mm:ss}.
     * </p>
     */
    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Track track = tracks.get(rowIndex);

        return switch (columnIndex) {
            case TrackTableConstants.COL_INDEX_TITLE -> track.getTitle();
            case TrackTableConstants.COL_INDEX_ARTIST -> track.getAuthor();
            case TrackTableConstants.COL_INDEX_DURATION -> formatDuration(track.getDuration());
            case TrackTableConstants.COL_INDEX_GENRE -> track.getGenre();
            case TrackTableConstants.COL_INDEX_YEAR -> track.getYear();
            default -> null;
        };
    }

    // =========================================================================
    // Metodi privati
    // =========================================================================

    /**
     * Converte una durata espressa in secondi nel formato leggibile {@code mm:ss}.
     *
     * @param totalSeconds la durata totale in secondi
     * @return la stringa formattata (es. "3:45" per 225 secondi)
     */
    private static String formatDuration(int totalSeconds) {
        int minutes = totalSeconds / SECONDS_PER_MINUTE;
        int seconds = totalSeconds % SECONDS_PER_MINUTE;
        return String.format(DURATION_FORMAT, minutes, seconds);
    }

    private static int parseDuration(String val, int fallback) {
        try {
            if (val.contains(":")) {
                String[] parts = val.split(":");
                int m = Integer.parseInt(parts[0]);
                int s = Integer.parseInt(parts[1]);
                return m * SECONDS_PER_MINUTE + s;
            }
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}

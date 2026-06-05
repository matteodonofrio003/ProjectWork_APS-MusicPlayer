package com.musicmanager.model.entities;

/**
 * Interfaccia per scorrere i brani in una playlist in modo sequenziale.
 * Disaccoppia la logica di navigazione dalla struttura dati sottostante.
 */
public interface PlaylistIterator {
    /**
     * Verifica se ci sono altri brani disponibili nella playlist.
     *
     * @return true se è presente un altro brano, false altrimenti
     */
    boolean hasNext();

    /**
     * Restituisce il prossimo brano nella playlist.
     *
     * @return Il prossimo oggetto {@link Track}
     * @throws java.util.NoSuchElementException se non ci sono più brani
     */
    Track next();
}

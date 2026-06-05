package com.musicmanager.model.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings({"java:S5778"})
public class PlaylistIteratorTest {
    private Playlist playlist;

    @BeforeEach
    public void setUp() {
        playlist = new Playlist("Test Playlist");
    }

    @Test
    public void testIteratorOnEmptyPlaylist() {
        PlaylistIterator iterator = playlist.createIterator();

        assertFalse(iterator.hasNext(), "Un iteratore su una playlist vuota non deve avere elementi successivi");
        assertThrows(NoSuchElementException.class, iterator::next, "Chiamare next() su playlist vuota deve lanciare NoSuchElementException");
    }

    @Test
    public void testSequentialIteratorWithElements() {
        // Aggiungiamo tracce vere tramite l'interfaccia (usiamo il metodo della Playlist per popolare la collection interna)
        playlist.addTrack("Title 1", "Author 1", 120, "Pop", 2021);
        playlist.addTrack("Title 2", "Author 2", 130, "Rock", 2022);
        
        PlaylistIterator iterator = playlist.createIterator();

        assertTrue(iterator.hasNext(), "L'iteratore deve avere elementi successivi");
        
        Track t1 = iterator.next();
        assertNotNull(t1);
        assertEquals("Title 1", t1.getTitle());

        assertTrue(iterator.hasNext(), "L'iteratore deve avere ancora un elemento");

        Track t2 = iterator.next();
        assertNotNull(t2);
        assertEquals("Title 2", t2.getTitle());

        assertFalse(iterator.hasNext(), "L'iteratore non deve avere ulteriori elementi");
        assertThrows(NoSuchElementException.class, iterator::next, "Chiamare next() oltre l'ultimo elemento deve lanciare NoSuchElementException");
    }

    @Test
    public void testMultipleHasNextCallsDoNotAdvancePosition() {
        playlist.addTrack("Title 1", "Author 1", 120, "Pop", 2021);
        
        PlaylistIterator iterator = playlist.createIterator();

        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());
        assertTrue(iterator.hasNext());

        Track t1 = iterator.next();
        assertNotNull(t1);
        assertEquals("Title 1", t1.getTitle());

        assertFalse(iterator.hasNext());
    }

    @Test
    public void testIndependentIterators() {
        playlist.addTrack("Title 1", "Author 1", 120, "Pop", 2021);

        PlaylistIterator it1 = playlist.createIterator();
        PlaylistIterator it2 = playlist.createIterator();

        assertTrue(it1.hasNext());
        assertTrue(it2.hasNext());

        it1.next();

        assertFalse(it1.hasNext(), "it1 deve essere esaurito");
        assertTrue(it2.hasNext(), "it2 deve essere indipendente da it1 e avere ancora l'elemento");
    }
}

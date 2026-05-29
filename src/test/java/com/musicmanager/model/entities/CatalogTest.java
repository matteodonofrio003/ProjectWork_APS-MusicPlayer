package com.musicmanager.model.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Year;

import static org.junit.jupiter.api.Assertions.*;

public class CatalogTest {

    private Catalog catalog;

    @BeforeEach
    public void setUp() {
        catalog = new Catalog();
    }

    @Test
    public void testValidTrackInsertion() {
        // Test di inserimento valido
        String title = "Stairway to Heaven";
        String author = "Led Zeppelin";
        int duration = 482; // secondi
        String genre = "Rock";
        int year = 1971;

        assertDoesNotThrow(() -> {
            catalog.addTrack(title, author, duration, genre, year);
        });

        assertEquals(1, catalog.getTracks().size(), "Il catalogo dovrebbe contenere esattamente 1 traccia");

        Track addedTrack = catalog.getTracks().get(0);
        assertEquals(title, addedTrack.getTitle());
        assertEquals(author, addedTrack.getAuthor());
        assertEquals(duration, addedTrack.getDuration());
        assertEquals(genre, addedTrack.getGenre());
        assertEquals(year, addedTrack.getYear());
    }

    @Test
    public void testInvalidTitle() {
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack(null, "Autore", 200, "Pop", 2000);
        }, "L'inserimento di un titolo null dovrebbe lanciare IllegalArgumentException");

        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("   ", "Autore", 200, "Pop", 2000);
        }, "L'inserimento di un titolo vuoto o composto solo da spazi dovrebbe lanciare IllegalArgumentException");
    }

    @Test
    public void testInvalidAuthor() {
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", null, 200, "Pop", 2000);
        }, "L'inserimento di un autore null dovrebbe lanciare IllegalArgumentException");

        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "", 200, "Pop", 2000);
        }, "L'inserimento di un autore vuoto dovrebbe lanciare IllegalArgumentException");
    }

    @Test
    public void testInvalidGenre() {
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "Autore", 200, null, 2000);
        }, "L'inserimento di un genere null dovrebbe lanciare IllegalArgumentException");

        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "Autore", 200, "   ", 2000);
        }, "L'inserimento di un genere vuoto dovrebbe lanciare IllegalArgumentException");
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, -1, -100 })
    public void testInvalidDuration(int invalidDuration) {
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "Autore", invalidDuration, "Pop", 2000);
        }, "L'inserimento di una durata <= 0 dovrebbe lanciare IllegalArgumentException");
    }

    @Test
    public void testInvalidYear() {
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "Autore", 200, "Pop", 1799); // Anno prima del 1800
        }, "Un anno precedente al 1800 dovrebbe lanciare IllegalArgumentException");

        int futureYear = Year.now().getValue() + 1;
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("Titolo", "Autore", 200, "Pop", futureYear); // Anno nel futuro
        }, "Un anno nel futuro dovrebbe lanciare IllegalArgumentException");
    }

    @Test
    public void testDuplicateTrackInsertion() {
        // Inserimento della traccia originale
        catalog.addTrack("Shape of You", "Ed Sheeran", 233, "Pop", 2017);

        // Tentativo di inserimento duplicato (stesso titolo e autore, case-insensitive)
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.addTrack("shape of you", "ED SHEERAN", 233, "Pop", 2017);
        }, "L'inserimento di una traccia duplicata dovrebbe lanciare IllegalArgumentException");

        // Verifica che il catalogo contenga ancora solo una traccia
        assertEquals(1, catalog.getTracks().size(), "Il catalogo non deve inserire la traccia duplicata");
    }
}

package com.musicmanager.model.entities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Suite di test per verificare la corretta implementazione della logica di modifica
 * degli attributi di una traccia (Task T3.2 - US-03).
 */
public class CatalogUpdateTest {

    private Catalog catalog;
    private Track originalTrack;

    @BeforeEach
    public void setUp() {
        catalog = new Catalog();
        // Inseriamo una traccia base da utilizzare per i test di modifica
        catalog.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        originalTrack = catalog.getTracks().get(0);
    }

    @Test
    public void testValidTrackUpdate() {
        // Aggiornamento con valori validi
        assertDoesNotThrow(() -> {
            catalog.updateTrack(originalTrack, "Bohemian Rhapsody (Remastered)", "Queen", 360, "Classic Rock", 1976);
        });

        // Verifichiamo che i metadati siano effettivamente cambiati
        assertEquals("Bohemian Rhapsody (Remastered)", originalTrack.getTitle());
        assertEquals("Queen", originalTrack.getAuthor());
        assertEquals(360, originalTrack.getDuration());
        assertEquals("Classic Rock", originalTrack.getGenre());
        assertEquals(1976, originalTrack.getYear());
        
        // Verifichiamo che il catalogo contenga ancora esattamente 1 traccia
        assertEquals(1, catalog.getTracks().size(), "Il numero di tracce nel catalogo non deve cambiare dopo un update");
    }

    @Test
    public void testUpdateWithInvalidTitle() {
        // Tentativo di aggiornamento con titolo nullo
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, null, "Queen", 354, "Rock", 1975);
        }, "L'aggiornamento con titolo null dovrebbe lanciare IllegalArgumentException");

        // Tentativo di aggiornamento con titolo vuoto
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, "   ", "Queen", 354, "Rock", 1975);
        }, "L'aggiornamento con titolo vuoto dovrebbe lanciare IllegalArgumentException");

        // Verifichiamo che i dati originali non siano stati sovrascritti (rollback garantito)
        assertEquals("Bohemian Rhapsody", originalTrack.getTitle());
    }

    @Test
    public void testUpdateWithInvalidDuration() {
        // Tentativo di aggiornamento con durata negativa o zero
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, "Bohemian Rhapsody", "Queen", -10, "Rock", 1975);
        }, "L'aggiornamento con durata negativa dovrebbe lanciare IllegalArgumentException");

        assertEquals(354, originalTrack.getDuration());
    }

    @Test
    public void testUpdateWithInvalidYear() {
        // Tentativo di aggiornamento con anno non valido (< 1800 o futuro)
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, "Bohemian Rhapsody", "Queen", 354, "Rock", 1700);
        });

        int futureYear = Year.now().getValue() + 1;
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, "Bohemian Rhapsody", "Queen", 354, "Rock", futureYear);
        });

        assertEquals(1975, originalTrack.getYear());
    }

    @Test
    public void testUpdateResultingInDuplicate() {
        // Aggiungiamo un'altra traccia al catalogo
        catalog.addTrack("Under Pressure", "Queen", 248, "Rock", 1981);
        
        // Tentiamo di modificare "Bohemian Rhapsody" facendola diventare uguale a "Under Pressure"
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(originalTrack, "Under Pressure", "Queen", 354, "Rock", 1975);
        }, "L'aggiornamento in duplicato dovrebbe lanciare IllegalArgumentException");
        
        // La modifica in se stessa (stesso titolo e autore) è consentita
        assertDoesNotThrow(() -> {
            catalog.updateTrack(originalTrack, "Bohemian Rhapsody", "Queen", 355, "Rock", 1975);
        });
    }

    @Test
    public void testUpdateTrackNotInCatalog() {
        // Creiamo una traccia che non è nel catalogo
        Track externalTrack = new ProxyTrack("Fake Title", "Fake Author", 100, "Pop", 2000, null);
        
        assertThrows(IllegalArgumentException.class, () -> {
            catalog.updateTrack(externalTrack, "New Title", "New Author", 100, "Pop", 2000);
        }, "L'aggiornamento di una traccia non presente nel catalogo dovrebbe lanciare IllegalArgumentException");
    }
}

package com.musicmanager.model.playback.state;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.musicmanager.model.entities.Playlist;
import com.musicmanager.model.entities.ProxyTrack;

class PlaybackContextConcurrencyTest {

    private PlaybackContext context;
    private Playlist playlist;

    @BeforeEach
    void setUp() {
        context = new PlaybackContext();
        playlist = new Playlist("Concur Playlist");
        
        // Tracce brevi per permettere il cambio traccia durante il riordinamento
        playlist.addTrack(new ProxyTrack("T1", "A1", 2, "Pop", 2000, null));
        playlist.addTrack(new ProxyTrack("T2", "A2", 2, "Pop", 2000, null));
        playlist.addTrack(new ProxyTrack("T3", "A3", 2, "Pop", 2000, null));
        playlist.addTrack(new ProxyTrack("T4", "A4", 2, "Pop", 2000, null));
        playlist.addTrack(new ProxyTrack("T5", "A5", 2, "Pop", 2000, null));
    }

    @Test
    @DisplayName("Riordinamento concorrente multi-thread non genera eccezioni e mantiene coerente la coda")
    void testRiordinamentoConcorrenteSenzaEccezioni() throws InterruptedException {
        context.loadPlaylist(playlist);
        
        AtomicReference<Exception> backgroundException = new AtomicReference<>();
        CountDownLatch playbackStarted = new CountDownLatch(1);
        CountDownLatch testFinished = new CountDownLatch(1);
        
        context.addObserver((track, time) -> {
            if (time >= 1) {
                playbackStarted.countDown();
            }
        });

        // Iniziamo la riproduzione
        context.play();
        
        // Aspettiamo che la riproduzione sia in corso stabilmente (almeno 1 sec di esecuzione)
        assertTrue(playbackStarted.await(3, TimeUnit.SECONDS), "Il thread di riproduzione non è partito in tempo");

        // Thread che effettua decine di riordinamenti concorrenti (simulando molteplici Drag&Drop ravvicinati)
        Thread reorderThread = new Thread(() -> {
            try {
                for (int i = 0; i < 50; i++) {
                    int from = (int) (Math.random() * 5);
                    int to = (int) (Math.random() * 5);
                    
                    // Chiamata concorrente
                    context.reorderQueue(from, to);
                    
                    Thread.sleep(10);
                }
            } catch (Exception e) {
                backgroundException.set(e);
            } finally {
                testFinished.countDown();
            }
        });
        
        reorderThread.start();
        
        // Aspettiamo che il thread di reorder abbia completato
        boolean finished = testFinished.await(5, TimeUnit.SECONDS);
        assertTrue(finished, "Il thread di riordinamento non è terminato nel tempo previsto");
        
        // Non devono esserci state eccezioni nel thread di background
        assertNull(backgroundException.get(), "Eccezione catturata durante il riordinamento concorrente: " + backgroundException.get());
        
        // Il contesto di playback deve essere rimasto stabile
        assertNotNull(context.getCurrentTrack(), "La traccia corrente non deve essere null, il player è crashato o disallineato");
        assertDoesNotThrow(() -> context.pause());
        
        assertEquals(5, context.getTracks().size(), "Il numero di tracce deve rimanere coerente nonostante il riordinamento");
    }
}

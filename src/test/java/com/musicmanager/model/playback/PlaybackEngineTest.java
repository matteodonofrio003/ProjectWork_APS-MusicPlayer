package com.musicmanager.model.playback;

import com.musicmanager.model.entities.PlaylistIterator;
import com.musicmanager.model.entities.Track;
import com.musicmanager.view.observers.PlaybackObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PlaybackEngineTest {

    private PlaybackEngine playbackEngine;
    private TestPlaybackObserver testObserver;

    @BeforeEach
    public void setUp() {
        playbackEngine = new PlaybackEngine();
        testObserver = new TestPlaybackObserver();
        playbackEngine.addObserver(testObserver);
    }

    @Test
    public void testSkipMiddleOfPlaylist() {
        // Arrange
        TestTrack t1 = new TestTrack("Traccia 1");
        TestTrack t2 = new TestTrack("Traccia 2");
        TestTrack t3 = new TestTrack("Traccia 3");
        PlaylistIterator iterator = new ArrayPlaylistIterator(t1, t2, t3);
        playbackEngine.setIterator(iterator);
        
        // Simulo l'avvio riproduzione (o primo skip per caricare la prima traccia)
        playbackEngine.skipTrack(); 
        assertEquals("Traccia 1", testObserver.getLastTrack().getTitle());
        
        // Act: Skip a metà coda
        playbackEngine.skipTrack(); 
        
        // Assert: Il sistema deve avanzare correttamente alla traccia immediatamente successiva
        assertEquals(2, testObserver.getUpdateCallCount(), "L'observer deve essere stato notificato 2 volte");
        assertSame(t2, testObserver.getLastTrack(), "La traccia notificata deve essere la seconda");
    }

    @Test
    public void testSkipLastTrackBoundaryCase() {
        // Arrange
        TestTrack t1 = new TestTrack("Traccia 1");
        TestTrack t2 = new TestTrack("Traccia 2");
        PlaylistIterator iterator = new ArrayPlaylistIterator(t1, t2);
        playbackEngine.setIterator(iterator);
        
        // Avanziamo fino all'ultima traccia
        playbackEngine.skipTrack(); // Carica T1
        playbackEngine.skipTrack(); // Carica T2
        
        // Act: Skip dell'ultima traccia (Boundary case)
        playbackEngine.skipTrack(); // Non ci sono più tracce
        
        // Assert: Il sistema deve gestire correttamente il fine coda notificando null
        assertEquals(3, testObserver.getUpdateCallCount(), "L'observer deve essere stato notificato 3 volte");
        assertNull(testObserver.getLastTrack(), "Saltando l'ultima traccia il motore deve notificare null");
    }

    @Test
    public void testSkipSingleTrackPlaylist() {
        // Arrange
        TestTrack t1 = new TestTrack("Unica Traccia");
        PlaylistIterator iterator = new ArrayPlaylistIterator(t1);
        playbackEngine.setIterator(iterator);
        
        // Act: Primo "play" che avvia l'unica traccia
        playbackEngine.skipTrack();
        assertSame(t1, testObserver.getLastTrack(), "Deve notificare l'unica traccia presente");
        
        // Act: Skip quando c'è un'unica traccia (e stiamo già su quella)
        playbackEngine.skipTrack();
        
        // Assert
        assertNull(testObserver.getLastTrack(), "Lo skip sull'unica traccia deve portare a fine playlist (null)");
    }

    @Test
    public void testDataStructureIndependence() {
        // Arrange: Dimostriamo l'indipendenza usando un iteratore custom generatore al volo,
        // che non usa né ArrayList né LinkedList, fornendo esclusivamente l'interfaccia PlaylistIterator.
        PlaylistIterator generatorIterator = new PlaylistIterator() {
            private int count = 0;
            @Override public boolean hasNext() { return count < 2; }
            @Override public Track next() { count++; return new TestTrack("Track Gen " + count); }
        };
        playbackEngine.setIterator(generatorIterator);
        
        // Act
        playbackEngine.skipTrack();
        Track first = testObserver.getLastTrack();
        
        playbackEngine.skipTrack();
        Track second = testObserver.getLastTrack();
        
        // Assert
        assertEquals("Track Gen 1", first.getTitle(), "L'Engine deve poter usare iteratori astratti indipendenti dalla struttura dati");
        assertEquals("Track Gen 2", second.getTitle(), "L'Engine avanza regolarmente senza logiche specifiche per liste");
    }

    @Test
    public void testSkipTrackWithoutIteratorSet() {
        // Arrange
        PlaybackEngine engineWithoutIterator = new PlaybackEngine();
        TestPlaybackObserver observer = new TestPlaybackObserver();
        engineWithoutIterator.addObserver(observer);

        // Act
        engineWithoutIterator.skipTrack();

        // Assert
        assertEquals(1, observer.getUpdateCallCount(), "L'observer deve essere notificato una volta");
        assertNull(observer.getLastTrack(), "La traccia notificata deve essere null in assenza di iteratore");
    }

    @Test
    public void testRemoveObserver() {
        // Arrange
        PlaylistIterator iterator = new ArrayPlaylistIterator(new TestTrack("T1"));
        playbackEngine.setIterator(iterator);
        
        // Rimuoviamo l'observer registrato in setUp
        playbackEngine.removeObserver(testObserver);

        // Act
        playbackEngine.skipTrack();

        // Assert
        assertEquals(0, testObserver.getUpdateCallCount(), "L'observer rimosso non deve ricevere notifiche");
    }

    // --- Manual Test Doubles ---

    private static class TestTrack implements Track {
        private final String title;

        public TestTrack(String title) { 
            this.title = title; 
        }

        @Override
        public String getTitle() { return title; }
        @Override
        public String getAuthor() { return "Test Author"; }
        @Override
        public int getDuration() { return 120; }
        @Override
        public String getGenre() { return "Pop"; }
        @Override
        public int getYear() { return 2021; }
        @Override
        public void play() {}
        @Override
        public void updateMetadata(String title, String author, int duration, String genre, int year) {}
    }

    private static class ArrayPlaylistIterator implements PlaylistIterator {
        private final Track[] tracks;
        private int currentIndex = 0;

        public ArrayPlaylistIterator(Track... tracks) {
            this.tracks = tracks;
        }

        @Override
        public boolean hasNext() {
            return currentIndex < tracks.length;
        }

        @Override
        public Track next() {
            if (!hasNext()) return null;
            return tracks[currentIndex++];
        }
    }

    private static class TestPlaybackObserver implements PlaybackObserver {
        private int updateCallCount = 0;
        private Track lastTrack = null;
        private int lastTime = -1;

        @Override
        public void update(Track track, int time) {
            updateCallCount++;
            lastTrack = track;
            lastTime = time;
        }

        public int getUpdateCallCount() {
            return updateCallCount;
        }

        public Track getLastTrack() {
            return lastTrack;
        }

        public int getLastTime() {
            return lastTime;
        }
    }
}

package com.musicmanager.controller;

import com.musicmanager.model.playback.PlaybackEngine;
import com.musicmanager.model.playback.strategy.SequentialStrategy;
import com.musicmanager.model.playback.state.PlaybackContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PlaybackControllerTest {

    @Test
    public void testHandleSkipDelegatesToEngine() {
        // Arrange
        TestPlaybackContext testContext = new TestPlaybackContext();
        // PlaybackEngine e una View dummy sono necessari per il costruttore unificato.
        PlaybackEngine dummyEngine = new PlaybackEngine(new SequentialStrategy());
        DummyPlaybackView dummyView = new DummyPlaybackView();
        PlaybackController controller = new PlaybackController(dummyEngine, dummyView, testContext);

        // Act
        controller.handleSkip();

        // Assert
        assertEquals(1, testContext.getSkipTrackCallCount(), "Il controller deve invocare skipTrack() sul Model esattamente una volta.");
    }

    // --- Manual Test Doubles ---

    /**
     * Sottoclasse di PlaybackContext usata come test double
     * per tracciare le chiamate ai metodi senza usare framework di mocking.
     */
    private static class TestPlaybackContext extends PlaybackContext {
        private int skipTrackCallCount = 0;

        @Override
        public void skipTrack() {
            skipTrackCallCount++;
        }

        public int getSkipTrackCallCount() {
            return skipTrackCallCount;
        }
    }

    /**
     * View dummy che soddisfa il contratto {@link com.musicmanager.view.PlaybackView}
     * senza alcuna logica, usata come collaboratore inerte nei test focalizzati
     * sullo skip.
     */
    private static class DummyPlaybackView implements com.musicmanager.view.PlaybackView {
        @Override public void addSequentialModeListener(Runnable action) { }
        @Override public void addShuffleModeListener(Runnable action) { }
        @Override public void addLoopModeListener(Runnable action) { }
        @Override public void onPlaybackModeChanged(com.musicmanager.model.playback.PlaybackMode mode) { }
    }
}

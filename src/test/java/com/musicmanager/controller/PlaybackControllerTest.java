package com.musicmanager.controller;

import com.musicmanager.model.playback.state.PlaybackContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PlaybackControllerTest {

    @Test
    public void testHandleSkipDelegatesToEngine() {
        // Arrange
        TestPlaybackEngine testEngine = new TestPlaybackEngine();
        PlaybackController controller = new PlaybackController(testEngine);

        // Act
        controller.handleSkip();

        // Assert
        assertEquals(1, testEngine.getSkipTrackCallCount(), "Il controller deve invocare skipTrack() sul Model esattamente una volta.");
    }

    // --- Manual Test Double ---

    /**
     * Sottoclasse di PlaybackContext usata come test double
     * per tracciare le chiamate ai metodi senza usare framework di mocking.
     */
    private static class TestPlaybackEngine extends PlaybackContext {
        private int skipTrackCallCount = 0;

        @Override
        public void skipTrack() {
            skipTrackCallCount++;
        }

        public int getSkipTrackCallCount() {
            return skipTrackCallCount;
        }
    }
}

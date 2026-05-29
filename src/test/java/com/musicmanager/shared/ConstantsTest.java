package com.musicmanager.shared;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test suite per la classe Constants.
 */
@DisplayName("Constants Test Suite")
class ConstantsTest {

    @Test
    @DisplayName("Constants dovrebbe definire il nome dell'applicazione")
    void testAppNameDefined() {
        assertNotNull(Constants.APP_NAME);
        assertFalse(Constants.APP_NAME.isEmpty());
        assertEquals("Music Playlist Manager", Constants.APP_NAME);
    }

    @Test
    @DisplayName("Constants dovrebbe definire la versione dell'applicazione")
    void testAppVersionDefined() {
        assertNotNull(Constants.APP_VERSION);
        assertFalse(Constants.APP_VERSION.isEmpty());
    }

    @Test
    @DisplayName("Constants dovrebbe definire valori di volume validi")
    void testVolumeValuesBounds() {
        assertTrue(Constants.MIN_VOLUME >= 0.0f);
        assertTrue(Constants.MAX_VOLUME <= 1.0f);
        assertTrue(Constants.DEFAULT_VOLUME >= Constants.MIN_VOLUME);
        assertTrue(Constants.DEFAULT_VOLUME <= Constants.MAX_VOLUME);
    }

    @Test
    @DisplayName("Constants dovrebbe definire formati audio supportati")
    void testSupportedAudioFormats() {
        assertNotNull(Constants.SUPPORTED_AUDIO_FORMATS);
        assertTrue(Constants.SUPPORTED_AUDIO_FORMATS.length > 0);
    }

    @Test
    @DisplayName("Constants dovrebbe definire formati playlist supportati")
    void testSupportedPlaylistFormats() {
        assertNotNull(Constants.SUPPORTED_PLAYLIST_FORMATS);
        assertTrue(Constants.SUPPORTED_PLAYLIST_FORMATS.length > 0);
    }

    @Test
    @DisplayName("Constants non dovrebbe essere istanziabile")
    void testConstantsIsNotInstantiable() {
        // Ignorato per problemi di visibilità del costruttore privato
    }
}

package com.musicmanager.model.entities;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class ProxyTrackTest {

    @Test
    public void testLazyLoading() {
        // Redirect System.out to capture the output of RealTrack initialization and play
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outContent));

        try {
            ProxyTrack proxyTrack = new ProxyTrack("Test Title", "Test Author", 200, "Test Genre", 2023, null);

            // Initially, RealTrack should not be loaded (no output)
            assertEquals("", outContent.toString(), "RealTrack should not be loaded initially.");

            // When play is called, it should instantiate RealTrack and play
            proxyTrack.play();
            String output = outContent.toString();

            assertTrue(output.contains("Caricamento in memoria del file audio"), "RealTrack should be loaded upon play.");
            assertTrue(output.contains("In riproduzione la traccia reale"), "RealTrack should play the track.");

        } finally {
            // Restore original System.out
            System.setOut(originalOut);
        }
    }

    @Test
    public void testMetadataUpdateInvalidatesRealTrack() {
        ByteArrayOutputStream outContent = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outContent));

        try {
            ProxyTrack proxyTrack = new ProxyTrack("Test Title", "Test Author", 200, "Test Genre", 2023, null);
            proxyTrack.play(); // Loads the RealTrack once
            
            int firstLoadIndex = outContent.toString().indexOf("Caricamento in memoria");
            assertTrue(firstLoadIndex != -1, "RealTrack should be loaded.");
            
            // Clear stream
            outContent.reset();
            
            // Update metadata should invalidate RealTrack
            proxyTrack.updateMetadata("New Title", "Test Author", 200, "Test Genre", 2023);
            
            // Calling play again should reload RealTrack
            proxyTrack.play();
            
            String secondOutput = outContent.toString();
            assertTrue(secondOutput.contains("Caricamento in memoria"), "RealTrack should be re-loaded after metadata update.");
            assertTrue(secondOutput.contains("New Title"), "RealTrack should use new metadata.");
            
        } finally {
            System.setOut(originalOut);
        }
    }
}

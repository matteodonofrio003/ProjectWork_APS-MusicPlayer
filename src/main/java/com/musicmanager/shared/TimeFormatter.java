package com.musicmanager.shared;

/**
 * Utility per la formattazione di durate temporali.
 */
public final class TimeFormatter {

    private TimeFormatter() {
        // utility class — non istanziabile
    }

    /**
     * Formatta una durata in secondi nel formato {@code m:ss}.
     *
     * @param seconds la durata in secondi (deve essere non negativa)
     * @return la stringa formattata; per durate negative restituisce "0:00"
     */
    public static String formatMinutesSeconds(int seconds) {
        if (seconds < 0) {
            return "0:00";
        }
        int minutes = seconds / 60;
        int secs = seconds % 60;
        return String.format("%d:%02d", minutes, secs);
    }
}

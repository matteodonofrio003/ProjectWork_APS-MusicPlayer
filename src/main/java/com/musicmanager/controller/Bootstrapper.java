package com.musicmanager.controller;

import com.musicmanager.model.entities.Catalog;
import com.musicmanager.view.observers.MainFrame;

import javax.swing.JOptionPane;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Bootstrapper è il punto d'ingresso principale e il Controller coordinatore 
 * dell'applicazione, come definito nell'architettura iniziale.
 */
public class Bootstrapper {

    private final Catalog catalog;
    private final MainFrame mainFrame;

    public Bootstrapper() {
        this.catalog = new Catalog();
        this.mainFrame = new MainFrame();

        // Registrazione dell'handler per il form di inserimento traccia (T1.3)
        this.mainFrame.addSubmitListener(new AddTrackHandler());
    }

    /**
     * Inizializza e rende visibile la View principale.
     */
    public void start() {
        mainFrame.setVisible(true);
    }

    public static void main(String[] args) {
        // Avvia l'applicazione sul thread dell'interfaccia grafica (EDT)
        java.awt.EventQueue.invokeLater(() -> {
            Bootstrapper app = new Bootstrapper();
            app.start();
        });
    }

    /**
     * Inner class che funge da Handler del Controller per l'inserimento
     * di una nuova traccia musicale nel catalogo.
     */
    private class AddTrackHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            // 1. Raccolta dati grezzi dalla View
            String title = mainFrame.getTitleInput();
            String author = mainFrame.getAuthorInput();
            String durationStr = mainFrame.getDurationInput();
            String genre = mainFrame.getGenreInput();
            String yearStr = mainFrame.getYearInput();

            try {
                // Parsing dei campi numerici
                int duration = Integer.parseInt(durationStr.trim());
                int year = Integer.parseInt(yearStr.trim());

                // 2. Traduzione dell'evento in invocazioni sul Model
                catalog.addTrack(title, author, duration, genre, year);

                // 3. Notifica di successo e pulizia form
                mainFrame.showMessage("Traccia inserita con successo nel catalogo!", "Successo", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.clearFields();

            } catch (NumberFormatException ex) {
                // Gestione errori di conversione formato (Controller)
                mainFrame.showMessage("Attenzione: Durata e Anno devono essere valori numerici interi.", 
                                      "Errore di Formato", 
                                      JOptionPane.WARNING_MESSAGE);
            } catch (IllegalArgumentException ex) {
                // Cattura eccezioni sollevate dal Model (validazione e duplicati) impedendo crash
                mainFrame.showMessage(ex.getMessage(), 
                                      "Errore di Inserimento", 
                                      JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}

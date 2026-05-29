package com.musicmanager.controller;

import com.musicmanager.model.CatalogModelAdapter;
import com.musicmanager.model.entities.Catalog;
import com.musicmanager.view.TrackCatalogView;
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
    private final CatalogModelAdapter model;
    private final MainFrame mainFrame;
    private final TrackCatalogView catalogView;
    private final CatalogController catalogController;

    public Bootstrapper() {
        this.catalog = new Catalog();
        // Il Catalog grezzo viene avvolto nell'Adapter, che aggiunge il
        // supporto al pattern Observer (assente nel Catalog).
        this.model = new CatalogModelAdapter(catalog);
        this.mainFrame = new MainFrame();
        this.catalogView = new TrackCatalogView();

        // Unificazione delle due interfacce: la tabella del catalogo viene
        // mostrata nella MainFrame, sotto il form di inserimento (US-02 + T1.3).
        this.mainFrame.setCatalogPanel(catalogView);

        // MVC/Observer: la View tabellare viene registrata come observer del
        // Model, così ogni inserimento aggiorna automaticamente la tabella.
        this.catalogController = new CatalogController(model, catalogView);

        // Registrazione dell'handler per il form di inserimento traccia (T1.3)
        this.mainFrame.addSubmitListener(new AddTrackHandler());
    }

    /**
     * Inizializza il catalogo, lo carica nella View e rende visibile la
     * finestra principale.
     */
    public void start() {
        // Dati dimostrativi iniziali: mostrano la tabella già popolata e
        // dimostrano il refresh automatico via Observer.
        seedDemoData();

        // Caricamento iniziale del catalogo nella View tabellare.
        catalogController.loadCatalog();

        mainFrame.setVisible(true);
    }

    /**
     * Inserisce alcune tracce di esempio nel Model per popolare la tabella
     * all'avvio dell'applicazione.
     */
    private void seedDemoData() {
        model.addTrack("Bohemian Rhapsody", "Queen", 354, "Rock", 1975);
        model.addTrack("Billie Jean", "Michael Jackson", 294, "Pop", 1982);
        model.addTrack("Smells Like Teen Spirit", "Nirvana", 301, "Grunge", 1991);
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

                // 2. Traduzione dell'evento in invocazioni sul Model.
                // Passa per l'Adapter: notifica gli observer -> la tabella del
                // catalogo si aggiorna automaticamente con la nuova traccia.
                model.addTrack(title, author, duration, genre, year);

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

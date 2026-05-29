package com.musicmanager.view.observers;

import com.musicmanager.model.entities.Track;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;

/**
 * Componente View principale (MainFrame) previsto dall'architettura nel package
 * view.observers.
 * È responsabile esclusivamente della renderizzazione dell'interfaccia
 * e della raccolta dell'input. Non contiene logica di business e delega
 * gli eventi al Controller.
 */
public class MainFrame extends JFrame implements PlaybackObserver {

    // Campi per il form di inserimento traccia (T1.3)
    private JTextField titleField;
    private JTextField authorField;
    private JTextField durationField;
    private JTextField genreField;
    private JTextField yearField;
    private JButton submitButton;

    public MainFrame() {
        super("Music Playlist Manager");
        initComponents();
    }

    private void initComponents() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // Dimensione ampliata per ospitare comodamente form + tabella catalogo
        setSize(900, 650);
        setLocationRelativeTo(null);

        // Creazione del pannello Form di inserimento all'interno del MainFrame
        JPanel formPanel = new JPanel(new GridLayout(6, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createTitledBorder("Inserimento Nuova Traccia (Catalogo)"));

        formPanel.add(new JLabel(" Titolo:"));
        titleField = new JTextField();
        formPanel.add(titleField);

        formPanel.add(new JLabel(" Autore:"));
        authorField = new JTextField();
        formPanel.add(authorField);

        formPanel.add(new JLabel(" Durata (secondi):"));
        durationField = new JTextField();
        formPanel.add(durationField);

        formPanel.add(new JLabel(" Genere:"));
        genreField = new JTextField();
        formPanel.add(genreField);

        formPanel.add(new JLabel(" Anno di pubblicazione:"));
        yearField = new JTextField();
        formPanel.add(yearField);

        formPanel.add(new JLabel("")); // Placeholder per allineamento
        submitButton = new JButton("Inserisci Traccia");
        formPanel.add(submitButton);

        // Aggiunge il form nella parte alta del layout
        add(formPanel, BorderLayout.NORTH);
    }

    /**
     * Inserisce il pannello del catalogo (la tabella delle tracce) nella parte
     * centrale del frame, sotto il form di inserimento.
     *
     * <p>Permette di unificare in un'unica finestra l'inserimento di un brano
     * (form in alto) e la visualizzazione del catalogo completo (tabella al
     * centro), che si aggiorna automaticamente ad ogni inserimento.</p>
     *
     * @param catalogPanel il componente che mostra il catalogo (es.
     *                     {@code TrackCatalogView}); non {@code null}
     */
    public void setCatalogPanel(Component catalogPanel) {
        JPanel container = new JPanel(new BorderLayout());
        container.setBorder(BorderFactory.createTitledBorder("Catalogo Tracce"));
        container.add(catalogPanel, BorderLayout.CENTER);
        add(container, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // Metodi per l'esposizione dell'input grezzo al Controller
    public String getTitleInput() {
        return titleField.getText();
    }

    public String getAuthorInput() {
        return authorField.getText();
    }

    public String getDurationInput() {
        return durationField.getText();
    }

    public String getGenreInput() {
        return genreField.getText();
    }

    public String getYearInput() {
        return yearField.getText();
    }

    /**
     * Permette al Controller di registrarsi per l'evento di inserimento.
     */
    public void addSubmitListener(ActionListener listener) {
        submitButton.addActionListener(listener);
    }

    /**
     * Ripulisce i campi testuali dopo un inserimento di successo.
     */
    public void clearFields() {
        titleField.setText("");
        authorField.setText("");
        durationField.setText("");
        genreField.setText("");
        yearField.setText("");
    }

    /**
     * Mostra un messaggio all'utente per feedback o errori di validazione.
     */
    public void showMessage(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(this, message, title, messageType);
    }

    /**
     * Implementazione del metodo dell'interfaccia PlaybackObserver.
     */
    @Override
    public void update(Track track, int time) {
        // Implementazione futura per l'aggiornamento della View durante il playback
    }
}

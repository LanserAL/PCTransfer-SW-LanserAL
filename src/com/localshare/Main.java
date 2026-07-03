package com.localshare;

import com.localshare.controller.MainController;
import com.localshare.model.FileServerModel;
import com.localshare.view.MainView;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Configurar el diseño visual nativo del sistema si está disponible
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Ignorar y usar estilo por defecto si falla
        }

        // Ejecutar la creación de la GUI en el Event Dispatch Thread (EDT) seguro
        SwingUtilities.invokeLater(() -> {
            FileServerModel model = new FileServerModel();
            MainView view = new MainView();
            new MainController(model, view);
            
            view.setVisible(true);
        });
    }
}

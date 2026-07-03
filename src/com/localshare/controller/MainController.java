package com.localshare.controller;

import com.localshare.model.FileServerModel;
import com.localshare.view.MainView;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.util.Arrays;

public class MainController {
    private FileServerModel model;
    private MainView view;

    public MainController(FileServerModel model, MainView view) {
        this.model = model;
        this.view = view;

        // Vincular los listeners de la vista
        this.view.addBuscarArchivosListener(e -> abrirSelectorArchivos());
        this.view.addAccionPrincipalListener(e -> ejecutarAccionPrincipal());
    }

    private void abrirSelectorArchivos() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setMultiSelectionEnabled(true);
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        
        int seleccion = fileChooser.showOpenDialog(view);
        if (seleccion == JFileChooser.APPROVE_OPTION) {
            File[] archivos = fileChooser.getSelectedFiles();
            model.setArchivosSeleccionados(Arrays.asList(archivos));
            view.setArchivosLista(model.getArchivosSeleccionados());
            view.setEstado("Archivos cargados correctamente.", Color.BLACK);
        }
    }

    private void ejecutarAccionPrincipal() {
        // Si el servidor ya está activo, la acción del botón es detenerlo
        if (model.isSirviendo()) {
            model.detenerServidor();
            view.alternarControlesInteractivas(true);
            view.setEstado("Servidor detenido.", Color.RED);
            return;
        }

        String titulo = view.getTituloText();
        if (titulo.isEmpty()) {
            JOptionPane.showMessageDialog(view, "Por favor, asigne un título antes de continuar.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (model.getArchivosSeleccionados().isEmpty()) {
            JOptionPane.showMessageDialog(view, "Debe seleccionar al menos un archivo.", "Validación", JOptionPane.WARNING_MESSAGE);
            return;
        }

        model.setTitulo(titulo);

        // Verificar si el usuario optó por exponer los archivos a la red local
        if (view.isExponerRedSelected()) {
            try {
                int puerto = 8080;
                model.iniciarServidor(puerto);
                
                // Obtener IP local de la máquina en la red local
                String ipLocal = InetAddress.getLocalHost().getHostAddress();
                view.alternarControlesInteractivas(false);
                view.setEstado("Servidor activo en http://" + ipLocal + ":" + puerto, new Color(0, 128, 0));
                
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(view, "Error al iniciar el servidor en el puerto 8080:\n" + ex.getMessage(), "Error de Red", JOptionPane.ERROR_MESSAGE);
                view.setEstado("Error al levantar el servicio.", Color.RED);
            }
        } else {
            view.setEstado("Datos procesados localmente (Servidor de red omitido).", Color.BLUE);
            JOptionPane.showMessageDialog(view, "Archivos titulados como '" + titulo + "' listos, pero no compartidos en red.", "Información", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}

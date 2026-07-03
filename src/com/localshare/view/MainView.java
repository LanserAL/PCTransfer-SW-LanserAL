package com.localshare.view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.List;

public class MainView extends JFrame {
    private JTextField txtTitulo;
    private JButton btnBuscarArchivos;
    private JTextArea txtAreaArchivos;
    private JCheckBox chkExponerRed;
    private JButton btnAccion;
    private JLabel lblEstado;

    public MainView() {
        setTitle("Compartidor de Archivos LAN (MVC)");
        setSize(500, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        // Panel Principal con márgenes
        JPanel panelPrincipal = new JPanel();
        panelPrincipal.setLayout(new BoxLayout(panelPrincipal, BoxLayout.Y_AXIS));
        panelPrincipal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Sección Título
        JPanel panelTitulo = new JPanel(new BorderLayout(5, 5));
        panelTitulo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        panelTitulo.add(new JLabel("Título de la publicación:"), BorderLayout.WEST);
        txtTitulo = new JTextField();
        panelTitulo.add(txtTitulo, BorderLayout.CENTER);

        // Sección Selección de Archivos
        JPanel panelArchivos = new JPanel(new BorderLayout(5, 5));
        panelArchivos.setBorder(BorderFactory.createTitledBorder("Archivos seleccionados"));
        txtAreaArchivos = new JTextArea(8, 30);
        txtAreaArchivos.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(txtAreaArchivos);
        btnBuscarArchivos = new JButton("Buscar Archivos...");
        panelArchivos.add(scrollPane, BorderLayout.CENTER);
        panelArchivos.add(btnBuscarArchivos, BorderLayout.SOUTH);

        // Sección Configuración de Red
        JPanel panelRed = new JPanel(new FlowLayout(FlowLayout.LEFT));
        chkExponerRed = new JCheckBox("¿Desea exponer los archivos por el puerto :8080 en la red local?");
        panelRed.add(chkExponerRed);

        // Barra de Estado y Botón de Acción Principal
        JPanel panelAcciones = new JPanel(new BorderLayout(10, 10));
        btnAccion = new JButton("Procesar / Iniciar");
        btnAccion.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblEstado = new JLabel("Estado: Esperando configuración...");
        lblEstado.setForeground(Color.BLUE);
        panelAcciones.add(btnAccion, BorderLayout.CENTER);
        panelAcciones.add(lblEstado, BorderLayout.SOUTH);

        // Añadir subpaneles al panel principal agregando espaciado
        panelPrincipal.add(panelTitulo);
        panelPrincipal.add(Box.createVerticalStrut(15));
        panelPrincipal.add(panelArchivos);
        panelPrincipal.add(Box.createVerticalStrut(10));
        panelPrincipal.add(panelRed);
        panelPrincipal.add(Box.createVerticalStrut(15));
        panelPrincipal.add(panelAcciones);

        add(panelPrincipal);
    }

    // Métodos para interactuar desde el Controlador
    public String getTituloText() { return txtTitulo.getText().trim(); }
    public boolean isExponerRedSelected() { return chkExponerRed.isSelected(); }
    
    public void setArchivosLista(List<File> archivos) {
        StringBuilder sb = new StringBuilder();
        for (File f : archivos) {
            sb.append(f.getName()).append(" (").append(f.getAbsolutePath()).append(")\n");
        }
        txtAreaArchivos.setText(sb.toString());
    }

    public void setEstado(String mensaje, Color color) {
        lblEstado.setText("Estado: " + mensaje);
        lblEstado.setForeground(color);
    }

    // Listeners para enlazar acciones de botones
    public void addBuscarArchivosListener(ActionListener listener) {
        btnBuscarArchivos.addActionListener(listener);
    }

    public void addAccionPrincipalListener(ActionListener listener) {
        btnAccion.addActionListener(listener);
    }

    public void alternarControlesInteractivas(boolean activado) {
        txtTitulo.setEnabled(activado);
        btnBuscarArchivos.setEnabled(activado);
        chkExponerRed.setEnabled(activado);
        btnAccion.setText(activado ? "Procesar / Iniciar" : "Detener Servidor");
    }
}

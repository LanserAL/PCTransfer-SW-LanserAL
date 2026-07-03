# Arquitectura de Software: Servidor Local de Archivos (Java + MVC)

Este documento detalla la estructura, flujo y código base para una aplicación de escritorio pequeña en Windows utilizando **Java**, siguiendo el patrón arquitectónico **MVC (Modelo-Vista-Controlador)**. La aplicación permite buscar archivos locales, asignarles un título y, opcionalmente, exponerlos en la red local a través del puerto `8080` mediante un servidor HTTP integrado.

---

## 1. Arquitectura del Proyecto (MVC)

El patrón **MVC** separa la aplicación en tres componentes interconectados para desacoplar la lógica de negocio de la interfaz de usuario:

* **Modelo (`Model`):** Gestiona los datos (el título, la lista de archivos seleccionados) y la lógica de negocio (el servidor HTTP local).
* **Vista (`View`):** La interfaz gráfica de usuario (GUI) desarrollada en `Swing` (usaremos Swing por su compatibilidad nativa directa).
* **Controlador (`Controller`):** Intermedia entre la Vista y el Modelo. Captura los eventos de la interfaz (clics en botones) y actualiza el Modelo o la Vista según corresponda.

### Estructura de Directorios Recomendada

```text
src/
└── com/
    └── localshare/
        ├── Main.java                 # Punto de entrada de la aplicación
        ├── model/
        │   └── FileServerModel.java  # Lógica del servidor y datos
        ├── view/
        │   └── MainView.java         # Ventana e interfaz gráfica (Swing)
        └── controller/
            └── MainController.java   # Coordinador de eventos y flujos
```

---

## 2. Código Fuente Base

A continuación se presenta una implementación limpia y modular utilizando exclusivamente librerías nativas de Java (JDK 8 o superior), evitando dependencias externas complejas.

### 2.1. El Modelo (`model/FileServerModel.java`)

Administra el estado de la aplicación y expone el servidor web utilizando `com.sun.net.httpserver.HttpServer`.

```java
package com.localshare.model;

import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class FileServerModel {
    private String titulo;
    private List<File> archivosSeleccionados;
    private HttpServer server;
    private boolean sirviendo;

    public FileServerModel() {
        this.archivosSeleccionados = new ArrayList<>();
        this.sirviendo = false;
    }

    // Getters y Setters
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public List<File> getArchivosSeleccionados() { return archivosSeleccionados; }
    public void setArchivosSeleccionados(List<File> archivos) { this.archivosSeleccionados = archivos; }

    public boolean isSirviendo() { return sirviendo; }

    // Lógica de negocio: Iniciar el servidor HTTP en el puerto 8080
    public void iniciarServidor(int puerto) throws IOException {
        if (sirviendo) return;

        // Escucha en todas las interfaces locales (0.0.0.0) para ser accesible en la LAN
        server = HttpServer.create(new InetSocketAddress(puerto), 0);
        
        // Contexto principal: Muestra una página de índice con los archivos
        server.createContext("/", exchange -> {
            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
            html.append("<title>").append(titulo != null ? titulo : "Compartición Local").append("</title>");
            html.append("<style>body{font-family:sans-serif; margin:40px; color:#333;} li{margin:10px 0;} a{color:#0066cc; text-decoration:none;} a:hover{text-decoration:underline;}</style>");
            html.append("</head><body>");
            html.append("<h1>").append(titulo != null ? titulo : "Archivos Compartidos").append("</h1>");
            html.append("<ul>");
            
            for (int i = 0; i < archivosSeleccionados.size(); i++) {
                html.append("<li><a href='/descargar?id=").append(i).append("'>")
                    .append(archivosSeleccionados.get(i).getName()).append("</a></li>");
            }
            
            html.append("</ul></body></html>");
            
            byte[] response = html.toString().getBytes("UTF-8");
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            OutputStream os = exchange.getResponseBody();
            os.write(response);
            os.close();
        });

        // Contexto de descarga de archivos individuales (con buffer para soportar archivos grandes)
        server.createContext("/descargar", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            try {
                if (query != null && query.startsWith("id=")) {
                    int id = Integer.parseInt(query.substring(3));
                    if (id >= 0 && id < archivosSeleccionados.size()) {
                        File file = archivosSeleccionados.get(id);
                        
                        exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
                        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"" + file.getName() + "\"");
                        exchange.sendResponseHeaders(200, file.length());
                        
                        try (OutputStream os = exchange.getResponseBody();
                             java.io.InputStream is = new java.io.FileInputStream(file)) {
                            byte[] buffer = new byte[4096];
                            int bytesRead;
                            while ((bytesRead = is.read(buffer)) != -1) {
                                os.write(buffer, 0, bytesRead);
                            }
                        }
                        return;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            // Respuesta por defecto en caso de error o archivo no encontrado
            String errorResponse = "404 - Archivo no encontrado";
            exchange.sendResponseHeaders(404, errorResponse.length());
            exchange.getResponseBody().write(errorResponse.getBytes());
            exchange.getResponseBody().close();
        });

        server.setExecutor(null); // Crea un ejecutor por defecto
        server.start();
        this.sirviendo = true;
    }

    public void detenerServidor() {
        if (server != null && sirviendo) {
            server.stop(0);
            this.sirviendo = false;
        }
    }
}
```

### 2.2. La Vista (`view/MainView.java`)

Diseño de la interfaz gráfica de usuario interactiva construida sobre Java Swing con distribución vertical limpia.

```java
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
```

### 2.3. El Controlador (`controller/MainController.java`)

Orquesta el comportamiento de la interfaz, lee los datos ingresados e invoca la lógica de red del modelo.

```java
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
```

### 2.4. El Punto de Entrada (`Main.java`)

Inicializa los componentes siguiendo el flujo correcto de hilos de la interfaz gráfica (`SwingUtilities`).

```java
package com.localshare;

import com.localshare.controller.MainController;
import com.localshare.model.FileServerModel;
import com.localshare.view.MainView;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Configurar el diseño visual nativo de Windows si está disponible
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
```

---

## 3. Consideraciones para el Entorno Local en Windows

Al ejecutar este desarrollo de entorno local en sistemas operativos Windows, tenga en cuenta las siguientes directivas técnicas obligatorias:

1. **Permisos del Firewall de Windows:** La primera vez que inicialice el software y active la casilla de red, Windows Defender Firewall lanzará una alerta interactiva. Es indispensable conceder permisos de acceso a redes **Privadas** (y Públicas si aplica) para que los dispositivos periféricos de la LAN puedan resolver la dirección IP.
2. **Misma Red Local (LAN/Wi-Fi):** Los dispositivos que intenten consumir los archivos (móviles, tablets u otras computadoras) deben estar conectados exactamente al mismo segmento de red o enrutador inalámbrico.
3. **Descubrimiento de la IP:** El programa resolverá automáticamente la dirección IP IPv4 de la interfaz activa (ej. `192.168.1.75`). Los clientes de tu red sólo tendrán que ingresar en su navegador web a: `http://192.168.1.75:8080`.

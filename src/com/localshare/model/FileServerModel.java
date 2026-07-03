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

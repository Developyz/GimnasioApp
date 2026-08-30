package com.gimnasio.servicio;

import com.gimnasio.dao.ConexionDB;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Copia de seguridad y restauración de la base de datos. Como toda la
 * información vive en un solo archivo SQLite, respaldar o restaurar es
 * simplemente copiar ese archivo hacia o desde donde elija el usuario
 * (un pendrive, una carpeta sincronizada con la nube, etc.).
 */
public class RespaldoServicio {

    /** Copia el archivo de la base actual al destino elegido por el usuario. */
    public void hacerCopia(File destino) throws IOException {
        Path origen = ConexionDB.obtenerRutaArchivoDb();
        Files.copy(origen, destino.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Reemplaza la base actual por un archivo de respaldo elegido por el
     * usuario. Los datos que hubiera antes de restaurar se pierden, por eso
     * la pantalla que llama a esto debe confirmar antes con el usuario.
     */
    public void restaurarCopia(File origen) throws IOException {
        Path destino = ConexionDB.obtenerRutaArchivoDb();
        Files.copy(origen.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
    }
}

package com.gimnasio.servicio;

import com.gimnasio.dao.ConexionDB;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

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
     *
     * 07/09/2026: antes esto era un simple Files.copy() sin ninguna
     * comprobación — si alguien elegía por error el archivo equivocado (el
     * PDF del reporte, una copia vieja corrupta, etc.), la base actual se
     * pisaba sin aviso y recién se notaba cuando el programa fallaba al
     * abrir. Ahora se valida el archivo elegido ANTES de tocar nada, y de
     * paso se guarda una copia de la base actual por si hace falta volver
     * atrás (ver validarBaseValida / respaldarAntesDeRestaurar).
     */
    public void restaurarCopia(File origen) throws IOException {
        validarBaseValida(origen);

        Path destino = ConexionDB.obtenerRutaArchivoDb();
        respaldarAntesDeRestaurar(destino);
        Files.copy(origen.toPath(), destino, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Confirma que el archivo elegido sea realmente una base de este
     * sistema (que tenga la tabla "socios") antes de dejar seguir. Si no
     * es un SQLite válido, o le falta esa tabla, corta acá — no se toca la
     * base actual.
     */
    private void validarBaseValida(File origen) throws IOException {
        if (!origen.exists() || !origen.isFile()) {
            throw new IOException("El archivo elegido no existe.");
        }
        String url = "jdbc:sqlite:" + origen.getAbsolutePath();
        try (Connection con = DriverManager.getConnection(url);
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(socios)")) {
            if (!rs.next()) {
                throw new IOException("El archivo elegido no es una copia de seguridad válida de este "
                        + "sistema (no se encontró la información de clientes adentro). No se tocó la base actual.");
            }
        } catch (SQLException e) {
            throw new IOException("El archivo elegido no es una base de datos válida. No se tocó la base actual.", e);
        }
    }

    /**
     * Guarda automáticamente una copia de la base actual, en la misma
     * carpeta y con la fecha/hora en el nombre, antes de reemplazarla —
     * para poder deshacer a mano si el archivo elegido para restaurar
     * resulta ser el incorrecto.
     */
    private void respaldarAntesDeRestaurar(Path baseActual) throws IOException {
        if (!Files.exists(baseActual)) {
            return;
        }
        String marcaTiempo = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path copiaSeguridad = baseActual.resolveSibling("gimnasio.antes-de-restaurar-" + marcaTiempo + ".db");
        Files.copy(baseActual, copiaSeguridad, StandardCopyOption.REPLACE_EXISTING);
    }
}

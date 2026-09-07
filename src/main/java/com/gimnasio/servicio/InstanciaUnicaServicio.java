package com.gimnasio.servicio;

import com.gimnasio.dao.ConexionDB;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 07/09/2026: evita que el programa quede abierto dos veces en la misma
 * computadora (ej. doble clic de más en el ícono, algo común con usuarios
 * no técnicos). Sin esto, dos instancias escribiendo al mismo tiempo
 * contra el mismo archivo SQLite pueden chocar con errores de "base de
 * datos bloqueada" — no corrompen los datos (SQLite se cuida solo), pero
 * el mensaje que ve el empleado del gimnasio es un error técnico que no
 * va a entender.
 *
 * Se usa un FileLock exclusivo sobre un archivo chico en la misma carpeta
 * que la base de datos: el sistema operativo lo libera solo apenas el
 * proceso termina (aunque sea de mala manera, con un crash), así que no
 * hace falta ningún mecanismo de limpieza aparte.
 *
 * Nota: esto NO trae al frente la ventana de la instancia que ya está
 * abierta —eso requeriría que las dos instancias se hablen entre sí, por
 * ejemplo con un socket local, bastante más infraestructura— solo evita
 * que se abra una segunda, mostrando un aviso en su lugar. Alcanza para
 * el problema real (dos copias escribiendo a la vez), no es la
 * experiencia ideal.
 */
public final class InstanciaUnicaServicio {

    private static FileChannel canal;
    private static FileLock lock;

    private InstanciaUnicaServicio() {
    }

    /** true si esta es la única instancia corriendo; false si ya hay otra abierta. */
    public static synchronized boolean adquirir() {
        try {
            Path archivoLock = ConexionDB.obtenerRutaArchivoDb().resolveSibling("gimnasio.lock");
            canal = FileChannel.open(archivoLock, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            lock = canal.tryLock();
            return lock != null;
        } catch (IOException | OverlappingFileLockException e) {
            // Si algo sale mal comprobando el lock (permisos raros, un
            // antivirus quisquilloso, etc.) se deja arrancar igual — mejor
            // un falso negativo acá que bloquear el programa entero por un
            // problema en esta comprobación, no en el negocio real.
            return true;
        }
    }
}

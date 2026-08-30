package com.gimnasio.servicio;

import com.gimnasio.dao.ConexionDB;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Locale;

/**
 * Controla que el programa solo corra en la computadora para la que se
 * generó la licencia — así, copiar la carpeta de instalación a otra
 * máquina para tener un segundo programa andando no alcanza sin mi
 * autorización.
 *
 * Cómo funciona, en criollo: cada computadora tiene un identificador propio
 * (el "ID de equipo", ver {@link #idDeEquipo()}). Para habilitar el
 * programa en una máquina, esa ID se firma con una clave privada que yo
 * guardo aparte, fuera de este proyecto — nunca viaja empaquetada con el
 * programa. Acá solo vive la clave pública correspondiente, que sirve para
 * COMPROBAR que una licencia es válida, pero no para fabricar una nueva.
 * Ver herramientas-dueno/LEEME-LICENCIAS.md para el paso a paso de cómo
 * genero una licencia nueva para un cliente.
 */
public class LicenciaServicio {

    private static final String NOMBRE_ARCHIVO_LICENCIA = "licencia.lic";

    // Clave pública RSA-2048 (X.509/DER en Base64) que corresponde a
    // herramientas-dueno/clave-privada-NO-COMPARTIR.pem. Esta mitad puede
    // viajar tranquila dentro del programa porque solo permite verificar
    // firmas, no crearlas.
    private static final String CLAVE_PUBLICA_BASE64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA/Py9sk+Y2oXRQ6OwBUJe"
          + "ZFE00AGMBa6Yudm7zVX3/GRuMa+dafBCAi6rHYYzGKuLSWRskW+Eh3C2oFrm+bsa"
          + "xDGojwHZL76LiVZk7fiF53qghRZDE+6c3qGsqpIoxx3RdyynQ0ndwO+/EoM8leRD"
          + "RGRzfSyTcIgcWBicZvodjyaZi7pD76+TtVLC14LRxQrpyR5eIgD+MfzbauFi38CX"
          + "sHcUSNgwBktVsBc7ApmVQbnqNVw4RSvgDpCY8AJ8S/GvCHCY5lyBpqGJ1Zm1PqlP"
          + "VSh3xO3UScKMuXkb7nvFh7EqUZxyXz7seeBG7mLIkikwnkOcMNP6mgj4JVqae7h+"
          + "TQIDAQAB";

    /** Un archivo de licencia ya parseado: qué computadora habilita y con qué firma. */
    private record RegistroLicencia(String idEquipo, String firma) {
    }

    /** true si ya hay una licencia instalada en este equipo y es válida para él. */
    public boolean estaLicenciado() {
        Path archivo = archivoLicencia();
        if (!Files.exists(archivo)) {
            return false;
        }
        try {
            RegistroLicencia registro = leerArchivo(archivo);
            return esValida(registro);
        } catch (Exception e) {
            // Un archivo corrupto o tocado a mano cuenta como "no
            // licenciado todavía", no como un error que rompa el arranque.
            return false;
        }
    }

    /** El identificador de esta computadora, para pedir (o generar) la licencia. */
    public String idDeEquipo() {
        return calcularIdEquipo();
    }

    /**
     * Copia un archivo .lic (por ejemplo, elegido con un selector de
     * archivos) a la carpeta de datos del programa, después de comprobar
     * que la firma es válida y que la licencia corresponde a esta misma
     * computadora. Si algo no cierra, no toca nada y explica por qué.
     */
    public void instalarLicencia(Path archivoOrigen) throws LicenciaInvalidaException {
        RegistroLicencia registro;
        try {
            registro = leerArchivo(archivoOrigen);
        } catch (IOException e) {
            throw new LicenciaInvalidaException("No se pudo leer el archivo de licencia.");
        }

        if (registro.idEquipo() == null || registro.firma() == null) {
            throw new LicenciaInvalidaException("El archivo de licencia no tiene el formato esperado.");
        }
        if (!registro.idEquipo().equalsIgnoreCase(calcularIdEquipo())) {
            throw new LicenciaInvalidaException(
                    "Esta licencia fue generada para otra computadora (el ID de equipo no coincide).");
        }
        if (!esValida(registro)) {
            throw new LicenciaInvalidaException("La firma de la licencia no es válida.");
        }

        try {
            Path destino = archivoLicencia();
            Files.createDirectories(destino.getParent());
            Files.copy(archivoOrigen, destino, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new LicenciaInvalidaException("No se pudo guardar la licencia: " + e.getMessage());
        }
    }

    private boolean esValida(RegistroLicencia registro) {
        if (registro.idEquipo() == null || registro.firma() == null) {
            return false;
        }
        if (!registro.idEquipo().equalsIgnoreCase(calcularIdEquipo())) {
            return false;
        }
        try {
            byte[] firma = Base64.getDecoder().decode(registro.firma().trim());
            Signature verificador = Signature.getInstance("SHA256withRSA");
            verificador.initVerify(clavePublica());
            verificador.update(registro.idEquipo().getBytes(StandardCharsets.UTF_8));
            return verificador.verify(firma);
        } catch (Exception e) {
            return false;
        }
    }

    private static PublicKey clavePublica() {
        try {
            byte[] der = Base64.getDecoder().decode(CLAVE_PUBLICA_BASE64);
            KeyFactory fabrica = KeyFactory.getInstance("RSA");
            return fabrica.generatePublic(new X509EncodedKeySpec(der));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            // La clave está embebida acá mismo y no depende de nada externo;
            // si esto falla es un problema del propio programa, no del uso.
            throw new IllegalStateException("No se pudo cargar la clave pública de licencias", e);
        }
    }

    /** Reutiliza la misma carpeta de datos que ya usa la base (AppData en Windows). */
    private static Path archivoLicencia() {
        return ConexionDB.obtenerRutaArchivoDb().getParent().resolve(NOMBRE_ARCHIVO_LICENCIA);
    }

    private static RegistroLicencia leerArchivo(Path archivo) throws IOException {
        String idEquipo = null;
        String firma = null;
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            String limpia = linea.trim();
            int igual = limpia.indexOf('=');
            if (igual <= 0) {
                continue;
            }
            String clave = limpia.substring(0, igual).trim();
            String valor = limpia.substring(igual + 1).trim();
            if (clave.equals("id-equipo")) {
                idEquipo = valor;
            } else if (clave.equals("firma")) {
                firma = valor;
            }
        }
        return new RegistroLicencia(idEquipo, firma);
    }

    /**
     * Identificador estable de esta computadora, calculado a partir del
     * MachineGuid que Windows le asigna a cada instalación: no cambia entre
     * reinicios, pero es distinto en cada máquina aunque se copie la
     * carpeta entera del programa a otra. Se muestra como 4 grupos de 4
     * caracteres para que sea fácil de leer y transcribir sin errores.
     */
    private static String calcularIdEquipo() {
        String base = obtenerIdentificadorCrudo();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(base.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                hex.append(String.format("%02x", b & 0xFF));
            }
            String recorte = hex.substring(0, 16).toUpperCase(Locale.ROOT);
            // Trucazo de regex: agrupa de a 4 caracteres e inserta un guion
            // después de cada grupo, salvo el último (el lookahead exige
            // que quede al menos un carácter más después del grupo).
            return recorte.replaceAll("(.{4})(?=.)", "$1-");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible en esta instalación de Java", e);
        }
    }

    private static String obtenerIdentificadorCrudo() {
        String guid = leerMachineGuidDeWindows();
        if (guid != null && !guid.isBlank()) {
            return guid;
        }
        // Fallback para cuando no se puede leer el registro de Windows (por
        // ejemplo, corriendo el programa en otro sistema operativo durante
        // el desarrollo, o si el comando "reg" llegara a fallar). Es más
        // débil que el MachineGuid porque se arma con datos que sí podrían
        // repetirse entre computadoras, pero evita que el programa quede
        // inutilizable fuera de Windows.
        String nombreEquipo = System.getenv("COMPUTERNAME");
        String usuario = System.getProperty("user.name", "");
        String sistema = System.getProperty("os.name", "");
        return "fallback:" + sistema + ":" + nombreEquipo + ":" + usuario;
    }

    private static String leerMachineGuidDeWindows() {
        try {
            Process proceso = new ProcessBuilder(
                    "reg", "query", "HKLM\\SOFTWARE\\Microsoft\\Cryptography", "/v", "MachineGuid")
                    .redirectErrorStream(true)
                    .start();
            String salida;
            try (var lector = proceso.inputReader(StandardCharsets.UTF_8)) {
                StringBuilder acumulado = new StringBuilder();
                lector.lines().forEach(l -> acumulado.append(l).append('\n'));
                salida = acumulado.toString();
            }
            proceso.waitFor();
            for (String linea : salida.split("\n")) {
                if (linea.contains("MachineGuid")) {
                    String[] partes = linea.trim().split("\\s+");
                    return partes[partes.length - 1];
                }
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }
}

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

/**
 * Herramienta de UN SOLO USO PARA MÍ (el dueño del código), no para el
 * cliente ni para dentro del programa — hermana de GenerarLicencia.java,
 * misma idea pero para otro problema: cuando el dueño de un gimnasio se
 * olvida la contraseña de "Panel de control"/"Reportes" (ver
 * DialogoAcceso, "¿Olvidaste tu contraseña?"), esto genera el código que
 * la destraba para ese equipo puntual.
 *
 * A diferencia de una licencia (un archivo .lic para cargar con un
 * selector de archivos), esto es un código corto para copiar/pegar o
 * dictar por teléfono — no hace falta mandarle ningún archivo al cliente,
 * lo escribe él mismo en el diálogo.
 *
 * Vive fuera de src/main/java a propósito, igual que GenerarLicencia.java:
 * Maven no lo compila ni lo empaqueta dentro del programa.
 *
 * Cómo se usa (ver LEEME-LICENCIAS.md para el paso a paso completo):
 *
 *   java RestablecerAcceso.java <ID-DE-EQUIPO>
 *
 * Ejemplo:
 *
 *   java RestablecerAcceso.java A1B2-C3D4-E5F6-1234
 *
 * Requiere Java 17+ y que clave-privada-NO-COMPARTIR.pem esté en esta
 * misma carpeta (o pasarle la ruta como segundo argumento) — es LA MISMA
 * clave privada que usa GenerarLicencia.java, no hace falta ninguna otra.
 */
public class RestablecerAcceso {

    // Tiene que coincidir EXACTO con RestablecimientoAccesoServicio.PREFIJO_FIRMADO
    // del programa — si no, el código que genere esta herramienta no va a
    // validar del otro lado.
    private static final String PREFIJO_FIRMADO = "RESTABLECER-ACCESO:";

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("Uso: java RestablecerAcceso.java <ID-DE-EQUIPO> [ruta-clave-privada.pem]");
            System.exit(1);
        }

        String idEquipo = args[0].trim().toUpperCase();
        Path archivoClave = args.length >= 2
                ? Path.of(args[1])
                : Path.of("clave-privada-NO-COMPARTIR.pem");

        if (!Files.exists(archivoClave)) {
            System.err.println("No se encontró la clave privada en: " + archivoClave.toAbsolutePath());
            System.err.println("Corré este comando desde la carpeta herramientas-dueno/, o pasá la ruta como segundo argumento.");
            System.exit(1);
        }

        PrivateKey clave = leerClavePrivada(archivoClave);
        String codigo = firmar(idEquipo, clave);

        System.out.println("Código de restablecimiento para el equipo " + idEquipo + ":");
        System.out.println();
        System.out.println(codigo);
        System.out.println();
        System.out.println("Pasaselo al cliente para que lo pegue en \"¿Olvidaste tu contraseña?\", dentro del");
        System.out.println("diálogo de acceso. Al cargarlo, el programa borra la contraseña anterior y le");
        System.out.println("deja elegir una nueva.");
        System.out.println();
        System.out.println("Ojo: este código solo sirve para ESE equipo puntual (no funciona en otra");
        System.out.println("computadora), pero no expira ni queda invalidado después de usarse una vez —");
        System.out.println("dáselo solo a quien corresponda, igual que harías con la contraseña misma.");
    }

    private static String firmar(String idEquipo, PrivateKey clave) throws Exception {
        Signature firmador = Signature.getInstance("SHA256withRSA");
        firmador.initSign(clave);
        firmador.update((PREFIJO_FIRMADO + idEquipo).getBytes(StandardCharsets.UTF_8));
        byte[] firma = firmador.sign();
        return Base64.getEncoder().encodeToString(firma);
    }

    private static PrivateKey leerClavePrivada(Path archivoClave) throws Exception {
        String pem = Files.readString(archivoClave, StandardCharsets.UTF_8);
        String base64 = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(base64);
        KeyFactory fabrica = KeyFactory.getInstance("RSA");
        return fabrica.generatePrivate(new PKCS8EncodedKeySpec(der));
    }
}

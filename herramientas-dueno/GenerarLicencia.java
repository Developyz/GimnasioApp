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
 * cliente ni para dentro del programa. Firma el "ID de equipo" que me pasa
 * un cliente con la clave privada de herramientas-dueno/ y genera el
 * archivo .lic que después se carga desde la pantalla "Activar el
 * programa" (DialogoLicencia) en la computadora de ese cliente.
 *
 * Vive fuera de src/main/java a propósito: Maven solo compila src/main/java,
 * así que esta clase nunca termina empaquetada dentro del .jar ni del
 * instalador que le llega al cliente.
 *
 * Cómo se usa (ver LEEME-LICENCIAS.md para el paso a paso completo):
 *
 *   java GenerarLicencia.java <ID-DE-EQUIPO> <archivo-salida.lic>
 *
 * Ejemplo:
 *
 *   java GenerarLicencia.java A1B2-C3D4-E5F6-1234 licencia-gimnasio-central.lic
 *
 * Requiere Java 17+ y que clave-privada-NO-COMPARTIR.pem esté en esta misma
 * carpeta (o pasarle la ruta como tercer argumento).
 */
public class GenerarLicencia {

    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Uso: java GenerarLicencia.java <ID-DE-EQUIPO> <archivo-salida.lic> [ruta-clave-privada.pem]");
            System.exit(1);
        }

        String idEquipo = args[0].trim().toUpperCase();
        Path archivoSalida = Path.of(args[1]);
        Path archivoClave = args.length >= 3
                ? Path.of(args[2])
                : Path.of("clave-privada-NO-COMPARTIR.pem");

        if (!Files.exists(archivoClave)) {
            System.err.println("No se encontró la clave privada en: " + archivoClave.toAbsolutePath());
            System.err.println("Corré este comando desde la carpeta herramientas-dueno/, o pasá la ruta como tercer argumento.");
            System.exit(1);
        }

        PrivateKey clave = leerClavePrivada(archivoClave);
        String firma = firmar(idEquipo, clave);

        String contenido = "id-equipo=" + idEquipo + "\n"
                + "firma=" + firma + "\n";
        Files.writeString(archivoSalida, contenido, StandardCharsets.UTF_8);

        System.out.println("Licencia generada: " + archivoSalida.toAbsolutePath());
        System.out.println("ID de equipo firmado: " + idEquipo);
        System.out.println("Pasale ese archivo .lic al cliente (o cargalo vos mismo con el botón \"Cargar licencia...\").");
    }

    private static String firmar(String idEquipo, PrivateKey clave) throws Exception {
        Signature firmador = Signature.getInstance("SHA256withRSA");
        firmador.initSign(clave);
        firmador.update(idEquipo.getBytes(StandardCharsets.UTF_8));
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

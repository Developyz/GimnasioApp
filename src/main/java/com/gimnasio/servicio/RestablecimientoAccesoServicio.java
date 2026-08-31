package com.gimnasio.servicio;

import com.gimnasio.dao.CredencialDAO;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.sql.SQLException;
import java.util.Base64;

/**
 * Qué pasa si el dueño se olvida la contraseña de acceso (Panel de
 * control/Reportes): como el programa no tiene servidor ni email para
 * mandar un "restablecer por correo", usa el mismo mecanismo que ya
 * existe para las licencias (ver LicenciaServicio) — un código corto
 * firmado con una clave privada que solo yo tengo, atado al ID de ESE
 * equipo puntual. El cliente me pasa su ID de equipo (lo muestra
 * DialogoAcceso), yo le genero el código con
 * herramientas-dueno/RestablecerAcceso.java, y al cargarlo acá se borra
 * la contraseña guardada — la próxima vez que se pida acceso, el
 * programa la hace crear de nuevo.
 *
 * El payload que se firma lleva un prefijo distinto ("RESTABLECER-
 * ACCESO:") al de una licencia (que firma el ID de equipo solo): aunque
 * las dos usan la misma clave, un archivo .lic nunca sirve como código
 * de restablecimiento, ni al revés — son firmas sobre textos distintos.
 *
 * Nota de seguridad: a diferencia de una licencia, este código no
 * "expira" ni queda invalidado después de usarse una vez (no hay
 * servidor que lleve la cuenta) — sigue siendo válido para ese mismo
 * equipo si se vuelve a usar. Es una limitación aceptada a propósito:
 * agregar esa contabilidad pediría guardar estado en algún lado, y para
 * el alcance actual (un solo cliente de confianza) no se justifica.
 */
public class RestablecimientoAccesoServicio {

    private static final String PREFIJO_FIRMADO = "RESTABLECER-ACCESO:";

    // Misma clave pública que LicenciaServicio.CLAVE_PUBLICA_BASE64 (tienen
    // que ser LA MISMA clave — el código lo genera la misma herramienta,
    // con la misma clave privada). Se repite acá en vez de compartirse
    // porque son dos usos conceptualmente distintos (activar el programa
    // vs. restablecer una contraseña), igual que el resto del código no
    // comparte los ayudantes de armado de diálogo entre DialogoLicencia y
    // DialogoAcceso.
    private static final String CLAVE_PUBLICA_BASE64 =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA/Py9sk+Y2oXRQ6OwBUJe"
          + "ZFE00AGMBa6Yudm7zVX3/GRuMa+dafBCAi6rHYYzGKuLSWRskW+Eh3C2oFrm+bsa"
          + "xDGojwHZL76LiVZk7fiF53qghRZDE+6c3qGsqpIoxx3RdyynQ0ndwO+/EoM8leRD"
          + "RGRzfSyTcIgcWBicZvodjyaZi7pD76+TtVLC14LRxQrpyR5eIgD+MfzbauFi38CX"
          + "sHcUSNgwBktVsBc7ApmVQbnqNVw4RSvgDpCY8AJ8S/GvCHCY5lyBpqGJ1Zm1PqlP"
          + "VSh3xO3UScKMuXkb7nvFh7EqUZxyXz7seeBG7mLIkikwnkOcMNP6mgj4JVqae7h+"
          + "TQIDAQAB";

    private final CredencialDAO credencialDAO = new CredencialDAO();

    /**
     * true si el código corresponde a ESTE equipo puntual y está firmado
     * con la clave privada correcta. No modifica nada por sí sola — quien
     * llama decide qué hacer con el resultado (ver DialogoAcceso).
     */
    public boolean validarCodigo(String idEquipo, String codigo) {
        if (idEquipo == null || codigo == null || codigo.isBlank()) {
            return false;
        }
        try {
            byte[] firma = Base64.getDecoder().decode(codigo.trim());
            Signature verificador = Signature.getInstance("SHA256withRSA");
            verificador.initVerify(clavePublica());
            verificador.update((PREFIJO_FIRMADO + idEquipo).getBytes(StandardCharsets.UTF_8));
            return verificador.verify(firma);
        } catch (Exception e) {
            // Base64 mal formado, firma con el formato viejo, etc. — todo
            // eso cuenta como "código inválido", no como un error aparte.
            return false;
        }
    }

    /** Borra la contraseña actual del dueño. Llamar solo después de validarCodigo() == true. */
    public void restablecer() throws SQLException {
        credencialDAO.borrar();
    }

    private static PublicKey clavePublica() {
        try {
            byte[] der = Base64.getDecoder().decode(CLAVE_PUBLICA_BASE64);
            KeyFactory fabrica = KeyFactory.getInstance("RSA");
            return fabrica.generatePublic(new X509EncodedKeySpec(der));
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            // La clave está embebida acá mismo y no depende de nada externo;
            // si esto falla es un problema del propio programa, no del uso.
            throw new IllegalStateException("No se pudo cargar la clave pública de restablecimiento", e);
        }
    }
}

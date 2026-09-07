package com.gimnasio.dao;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.ResultSet;
import java.sql.Statement;

/**
 * Punto único para abrir conexiones a la base de datos. La base es un solo
 * archivo SQLite que vive en la carpeta de datos del usuario (AppData en
 * Windows), y se crea sola —con sus tablas y los planes de ejemplo— la
 * primera vez que se abre el programa. No hay nada que instalar ni
 * configurar aparte.
 */
public final class ConexionDB {

    private static final String NOMBRE_ARCHIVO_DB = "gimnasio.db";

    private ConexionDB() {
    }

    public static synchronized Connection obtenerConexion() throws SQLException {
        Path archivoDb = rutaArchivoDb();
        boolean esNueva = !Files.exists(archivoDb);

        String url = "jdbc:sqlite:" + archivoDb.toAbsolutePath();
        Connection con = DriverManager.getConnection(url);

        // SQLite trae las claves foráneas (y el ON DELETE CASCADE) apagadas
        // por defecto en cada conexión; hay que prenderlas a mano.
        try (Statement st = con.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
        }

        if (esNueva) {
            inicializarEsquema(con);
        } else {
            // Una base que ya existía antes de agregar una tabla nueva al
            // esquema (como credencial_dueno) nunca vuelve a correr
            // schema.sql entero, así que esa tabla se asegura acá aparte.
            // CREATE TABLE IF NOT EXISTS no toca nada si ya está creada.
            asegurarTablasNuevas(con);
        }

        return con;
    }

    /** Ruta completa al archivo de la base, para poder respaldarlo o restaurarlo. */
    public static Path obtenerRutaArchivoDb() {
        return rutaArchivoDb();
    }

    /** Carpeta de datos del usuario donde vive el archivo de la base (se crea si no existe). */
    private static Path rutaArchivoDb() {
        String appData = System.getenv("APPDATA");
        Path carpeta = (appData != null && !appData.isBlank())
                ? Path.of(appData, "GimnasioApp")
                : Path.of(System.getProperty("user.home"), ".gimnasio-app");
        try {
            Files.createDirectories(carpeta);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear la carpeta de datos: " + carpeta, e);
        }
        return carpeta.resolve(NOMBRE_ARCHIVO_DB);
    }

    /** Corre db/schema.sql entero contra una base recién creada (vacía). */
    private static void inicializarEsquema(Connection con) throws SQLException {
        String script = leerSchemaSql();
        try (Statement st = con.createStatement()) {
            for (String sentencia : script.split(";")) {
                String limpia = sentencia.trim();
                if (!limpia.isEmpty()) {
                    st.execute(limpia);
                }
            }
        }
    }

    private static void asegurarTablasNuevas(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS credencial_dueno ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1), "
                    + "hash VARCHAR(64) NOT NULL, "
                    + "sal VARCHAR(32) NOT NULL)");
        }

        // 30/08/2026: pagos no tenía plan_id (el plan bajo el que se hizo
        // ESE pago puntual) — una base creada antes de este cambio no pasa
        // de nuevo por schema.sql, así que la columna se agrega acá.
        //
        // OJO (31/08/2026): a diferencia de CREATE TABLE/INDEX, el ALTER
        // TABLE de SQLite NO admite "ADD COLUMN IF NOT EXISTS" (esa
        // cláusula es de Postgres/MySQL, no de SQLite) — usarla tiraba un
        // error de sintaxis SQL en cada conexión contra una base ya
        // existente, y ESE era el motivo real del crash al abrir el
        // programa. Ahora se pregunta primero, con PRAGMA table_info, si
        // la columna ya existe, y solo se agrega si falta.
        if (!columnaExiste(con, "pagos", "plan_id")) {
            try (Statement st = con.createStatement()) {
                st.execute("ALTER TABLE pagos ADD COLUMN plan_id INTEGER REFERENCES planes(id)");
            }
        }

        // 07/09/2026: mismas migraciones idempotentes de arriba, para las
        // tres cosas que salieron de la auditoría de integridad y reglas
        // de negocio (ver CHANGELOG.md).
        if (!columnaExiste(con, "pagos", "plan_nombre")) {
            try (Statement st = con.createStatement()) {
                st.execute("ALTER TABLE pagos ADD COLUMN plan_nombre VARCHAR(100)");
            }
        }
        if (!columnaExiste(con, "socios", "eliminado")) {
            try (Statement st = con.createStatement()) {
                st.execute("ALTER TABLE socios ADD COLUMN eliminado INTEGER NOT NULL DEFAULT 0");
            }
        }
        if (!columnaExiste(con, "planes", "activo")) {
            try (Statement st = con.createStatement()) {
                st.execute("ALTER TABLE planes ADD COLUMN activo INTEGER NOT NULL DEFAULT 1");
            }
        }
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS correcciones_pago ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "pago_id INTEGER NOT NULL REFERENCES pagos(id) ON DELETE CASCADE, "
                    + "fecha_correccion TEXT NOT NULL DEFAULT (CURRENT_TIMESTAMP), "
                    + "fecha_pago_anterior TEXT NOT NULL, "
                    + "monto_anterior NUMERIC(10, 2) NOT NULL, "
                    + "fecha_vencimiento_anterior TEXT NOT NULL, "
                    + "metodo_pago_anterior VARCHAR(30))");
        }
    }

    /** Ve si una columna ya existe en una tabla, para migraciones idempotentes tipo ALTER TABLE. */
    private static boolean columnaExiste(Connection con, String tabla, String columna) throws SQLException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(" + tabla + ")")) {
            while (rs.next()) {
                if (columna.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String leerSchemaSql() {
        try (InputStream in = ConexionDB.class.getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("No se encontró db/schema.sql en el classpath");
            }
            StringBuilder contenido = new StringBuilder();
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = lector.readLine()) != null) {
                    String sinEspacios = linea.trim();
                    if (sinEspacios.isEmpty() || sinEspacios.startsWith("--")) {
                        continue;
                    }
                    contenido.append(linea).append('\n');
                }
            }
            return contenido.toString();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer db/schema.sql", e);
        }
    }
}

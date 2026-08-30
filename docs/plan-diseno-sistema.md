# Sistema de Gestión de Gimnasio — Plan de Diseño

## Objetivo

Reemplazar el cuaderno de anotaciones por una aplicación de escritorio en Java que corre en la computadora de recepción. La idea no es solo "digitalizar" la lista de socios, sino darle a quien atiende el mostrador cosas que un cuaderno no puede: saber en un vistazo quién está al día, quién vence esta semana, y cuánto entró de plata este mes, sin tener que revisar página por página.

## Estado actual

El MVP completo ya está construido y probado de punta a punta: registro de socios, control de pagos y vencimientos, alertas, reportes, exportación a Excel/PDF, edición/eliminación desde la tabla, respaldo/restauración de la base, licencia por equipo, y un instalador de Windows de un solo archivo que no depende de nada externo. El diseño visual quedó en negro y amarillo (incluida la barra de título, hecha a medida), y los montos se manejan en guaraníes. El resto de este documento describe el diseño tal como quedó implementado, no solo el plan original.

## Alcance de la primera versión (MVP)

La primera versión se enfoca en cuatro capacidades, elegidas porque son las que más dolor le sacan al día a día de la recepción:

1. **Registro de socios** — alta, edición, búsqueda y eliminación de la ficha de cada persona (esta última con confirmación, ya que borra también su historial de pagos).
2. **Control de pagos y vencimientos** — cada pago registrado calcula automáticamente la próxima fecha de vencimiento según el plan.
3. **Alertas de cuotas por vencer** — una vista que agrupa a los socios por estado (al día, por vencer, vencido) sin que nadie tenga que hacer la cuenta a mano.
4. **Reportes básicos** — ingresos del mes y cantidad de socios activos/inactivos, para que el dueño pueda ver de un pantallazo cómo viene el negocio.

Ya sumadas durante el desarrollo (originalmente pensadas para más adelante, pero se adelantaron): exportación del listado de socios a Excel y del reporte mensual a PDF, edición/eliminación de un socio con clic derecho desde la tabla, respaldo/restauración de la base de datos, y licencia por equipo.

Quedan fuera de esta versión (contempladas para más adelante): check-in diario, recordatorios automáticos por email/WhatsApp, y múltiples usuarios/computadoras. Se detallan en el roadmap más abajo.

## Stack tecnológico

| Componente | Elección | Por qué |
|---|---|---|
| Lenguaje | Java 17+ | Pedido explícito, y es un buen fit para una app de escritorio robusta. |
| Interfaz | JavaFX (con FXML) | Es el framework de escritorio moderno estándar en Java; permite separar diseño de lógica. |
| Base de datos | SQLite (un solo archivo, embebido en el propio programa) | Se evaluó PostgreSQL primero, pero se migró a SQLite para que el instalador final no dependa de instalar y configurar un servicio de base de datos aparte en la computadora del gimnasio. La base es un archivo (`gimnasio.db`) que la propia aplicación crea sola, con sus tablas y datos de ejemplo, la primera vez que se abre. |
| Acceso a datos | JDBC directo (driver `org.xerial:sqlite-jdbc`, sin ORM) | El modelo de datos es chico (3 tablas); un ORM agregaría complejidad sin necesidad real. |
| Exportación | Apache POI (Excel) y Apache PDFBox (PDF) | Ambas con licencia permisiva (Apache), relevante porque el software se piensa vender. |
| Licencias | Firma digital RSA-2048 (`java.security`, sin librerías externas) | Ver "Protección contra copiado" más abajo. Se eligió la API estándar de Java en vez de sumar una dependencia nueva porque el esquema es simple (firmar un identificador de equipo) y no lo justifica. |
| Build / dependencias | Maven | Estándar, buena integración con JavaFX y con el empaquetado final (instalador `.exe`). |
| Empaquetado | `jpackage` (incluido en el JDK) + WiX Toolset, todo orquestado desde el propio `pom.xml` | Un solo comando (`mvn clean package`) compila, junta dependencias y genera el instalador — sin pasos manuales sueltos. |

Con esta combinación, la app es un único instalador (`Gimnasio-1.0.exe`) que ya trae adentro el motor de Java y el motor de base de datos. La computadora del gimnasio no necesita tener instalado ni Java ni ningún servicio de base de datos aparte.

## Arquitectura

La aplicación se organiza en capas para que la lógica de negocio (cálculo de vencimientos, reglas de alertas) no quede mezclada con las pantallas:

```mermaid
graph TD
    A["Vista (JavaFX / FXML)<br/>Pantallas: Dashboard, Socios, Ficha, Alertas, Reportes"] --> B["Controladores<br/>Responden a clicks y cargan datos en pantalla"]
    B --> C["Servicios<br/>Reglas de negocio: estado de cuota, cálculo de vencimiento, exportación"]
    C --> D["DAO (Data Access Objects)<br/>Consultas SQL a la base"]
    D --> E[("SQLite<br/>gimnasio.db (archivo local, en la carpeta de datos del usuario)")]
```

Esta separación es la que permitió, por ejemplo, migrar de PostgreSQL a SQLite tocando solo la capa de DAO (y una consulta puntual que usaba una función exclusiva de Postgres) sin cambiar ni una pantalla ni una regla de negocio.

## Modelo de datos

Tres tablas cubren el MVP completo:

```mermaid
erDiagram
    PLANES ||--o{ SOCIOS : "tiene"
    SOCIOS ||--o{ PAGOS : "registra"

    PLANES {
        int id PK
        string nombre
        numeric precio
        int duracion_dias
    }
    SOCIOS {
        int id PK
        string nombre
        string apellido
        string dni "se muestra como C.I. en pantalla"
        string telefono
        string email
        text fecha_alta
        int plan_id FK
        string estado
    }
    PAGOS {
        int id PK
        int socio_id FK
        text fecha_pago
        numeric monto
        text fecha_vencimiento
        string metodo_pago
    }
```

**Planes**: define los productos que vende el gimnasio ("Mensual normal" y "Mensual con entrenador", editables), con su precio en guaraníes y duración en días. Esto evita hardcodear precios y permite que el dueño los cambie sin tocar código. Al eliminar un socio, sus pagos se borran en cascada automáticamente.

**Socios**: la ficha de cada persona. El campo interno se sigue llamando `dni`, pero en toda la interfaz (pantallas, exportaciones) se muestra como "C.I.", que es como se le dice en Paraguay. El campo `estado` (activo / inactivo) se puede dar de baja manualmente sin borrar el historial.

**Pagos**: cada vez que un socio paga la cuota, se genera un registro acá. La `fecha_vencimiento` se calcula automáticamente como `fecha_pago + duración del plan`, y es la que alimenta las alertas y el dashboard. Las fechas se guardan como texto en formato `YYYY-MM-DD` (el estándar recomendado para trabajar fechas con SQLite, que no tiene un tipo de dato de fecha nativo).

## Pantallas principales

**Dashboard (pantalla de inicio)**: lo primero que ve la recepcionista al abrir el programa. Muestra los números clave del negocio y una lista de próximos vencimientos, con el estado de cada socio marcado con una "pastilla" de color.

**Listado de socios**: tabla con búsqueda instantánea por nombre o C.I., columna de "Último pago", y un color por estado (verde = al día, amarillo = por vencer, rojo = vencido, gris = sin pagos). Clic derecho sobre un socio abre un menú para editar su ficha o eliminarlo (con confirmación); doble clic abre la ficha directamente. Un botón exporta el listado completo a Excel.

**Ficha de socio**: datos personales, plan contratado, y la sección "Registrar pago" (monto, método) ubicada antes del botón "Guardar datos" — así el flujo de alta y primer pago queda en el orden natural en que se completa. Debajo, el historial completo de pagos del socio.

**Alertas de vencimiento**: vista filtrada que junta a todos los socios por vencer o vencidos, pensada para que la recepcionista la revise al empezar el turno y sepa a quién avisar.

**Reportes**: ingresos del mes actual comparado con el anterior (en guaraníes), cantidad de socios activos vs. inactivos, botón para exportar el reporte a PDF, y los botones de "Hacer copia de seguridad" / "Restaurar copia de seguridad" del archivo de la base.

## Diseño visual

Tema negro y amarillo en toda la aplicación, incluida la barra de título de las ventanas — algo que Windows no permite personalizar de forma nativa, así que se resolvió con una barra de título hecha a medida (`BarraTitulo`): la ventana nativa se oculta (`StageStyle.UNDECORATED`) y se reemplaza por una propia, arrastrable, con sus propios botones de minimizar/maximizar/cerrar, que sí puede pintarse con el CSS de la app. Esto se aplica tanto a la ventana principal como a la ficha de socio (ventana modal).

## Reglas de negocio: cómo se calculan los vencimientos

Cuando se registra un pago, el sistema suma la duración del plan a la fecha de pago para obtener la fecha de vencimiento. A partir de ahí, cada socio cae en uno de cuatro estados, calculados en el momento (no se guardan en la base, para que nunca queden desactualizados):

- **Al día**: faltan más de 7 días para el vencimiento.
- **Por vencer**: quedan 7 días o menos.
- **Vencido**: la fecha de vencimiento ya pasó.
- **Sin pagos**: el socio todavía no tiene ningún pago registrado.

Este cálculo vive en la capa de Servicios (no en la Vista ni en el DAO), así que el mismo criterio se puede reusar en el dashboard, en el listado y en las alertas sin duplicar lógica.

## Estructura del proyecto (paquetes Java)

```
gimnasio-app/
├── src/main/java/com/gimnasio/
│   ├── modelo/          → Socio, Plan, Pago, EstadoCuota, SocioConEstado, CredencialDueno, Moneda, Fechas
│   ├── dao/              → ConexionDB, SocioDAO, PlanDAO, PagoDAO, CredencialDAO (consultas SQL contra SQLite)
│   ├── servicio/         → SocioServicio (reglas de negocio), ReporteServicio, ExportacionServicio (Excel/PDF),
│   │                        AutenticacionServicio (password del dueño), RespaldoServicio (copia/restauración
│   │                        de la base), LicenciaServicio (licencia por equipo)
│   ├── controlador/      → un controlador por pantalla + BarraTitulo, CeldaEstado (celdas de tabla),
│   │                        DialogoAcceso (password del dueño), DialogoLicencia (activación del equipo)
│   ├── MainApp.java      → arranque de la aplicación JavaFX (primero valida la licencia, después abre la ventana)
│   └── Launcher.java     → punto de entrada real (evita un bug conocido de JavaFX al lanzar por classpath)
├── src/main/resources/
│   ├── fxml/              → una pantalla por archivo (dashboard, socios, ficha_socio, alertas, reportes, main-shell)
│   ├── styles/app.css     → tema negro y amarillo de toda la app
│   └── db/schema.sql      → se ejecuta solo, la primera vez que la app no encuentra la base
├── herramientas-dueno/   → NO se compila con el proyecto ni viaja en el instalador. Clave privada de
│   │                        licencias + la herramienta de línea de comandos para generarlas. Ver
│   │                        herramientas-dueno/LEEME-LICENCIAS.md.
└── pom.xml
```

## Instalación y distribución: qué ve el dueño

El dueño o la recepcionista nunca ven código, terminal, ni la base de datos. Lo único con lo que interactúan es un instalador, la pantalla de activación la primera vez, y después un ícono que abre el programa como cualquier otro de Windows.

**Se entrega un instalador nativo, no un `.jar` suelto.** Un `.jar` a secas necesita que esa PC tenga Java instalado, y si se abre con doble clic sin más, a veces aparece de fondo una consola negra — mala primera impresión para alguien no técnico. En vez de eso, se empaqueta con `jpackage` para generar un instalador `.exe` de Windows que ya incluye el motor de Java adentro. El resultado es un ícono normal en el Escritorio y el Menú Inicio, sin ventana de consola, sin depender de que la PC tenga Java instalado de antes.

**No hay ninguna pieza extra que instalar en esa PC.** A diferencia del plan original con PostgreSQL (que hubiera requerido instalar y dejar corriendo un servicio de base de datos aparte), con SQLite el instalador ya trae todo. La base de datos es un archivo que el propio programa crea solo, la primera vez que se abre, en la carpeta de datos del usuario de Windows. El dueño no ve ni toca nada de esto.

Todo el proceso de build (compilar, juntar dependencias, generar el instalador) quedó automatizado en el propio `pom.xml`: correr `mvn clean package` (o el equivalente desde NetBeans) hace todo en un solo paso, sin scripts ni comandos sueltos que recordar.

## Protección contra copiado (licencias)

El programa no arranca en una computadora hasta que tiene instalada una licencia válida para esa máquina puntual — así, copiar la carpeta de instalación a otra computadora para tener un segundo programa andando sin autorización no alcanza.

**Cómo funciona**: cada computadora tiene un "ID de equipo" propio, calculado a partir de un identificador que Windows le asigna a cada instalación (persiste entre reinicios, pero es distinto en cada máquina). La primera vez que se abre el programa en un equipo sin licencia, `DialogoLicencia` muestra ese ID y deja cargar un archivo `.lic`. Ese archivo es el ID firmado digitalmente (RSA-2048 + SHA-256) con una clave privada que solo yo tengo, guardada fuera del proyecto (`herramientas-dueno/clave-privada-NO-COMPARTIR.pem`, nunca se sube a ningún lado ni se empaqueta con el programa). El programa trae adentro (embebida en `LicenciaServicio`) solo la clave pública correspondiente: alcanza para *comprobar* que una firma es válida, pero no para *fabricar* una nueva, así que nadie puede generar una licencia trucha sin la clave privada.

Una vez cargada, la licencia queda guardada junto al archivo de la base (`licencia.lic`, misma carpeta que `gimnasio.db` en `AppData`) y no se vuelve a pedir. Como esa carpeta no se toca al reinstalar o actualizar el programa, una actualización futura (reemplazar el instalador) no hace perder la licencia — solo una reinstalación completa de Windows, o borrar esa carpeta a mano, la resetea.

Ver `herramientas-dueno/LEEME-LICENCIAS.md` para el paso a paso de cómo generar una licencia nueva para un cliente.

## Roadmap

**Fase 1 — MVP: ✅ completa**
Registro de socios, control de pagos y vencimientos, alertas, reportes básicos.

**Fase 2 — Comodidades adicionales**
- ✅ Exportar el listado de socios y el reporte mensual a Excel/PDF.
- ✅ Editar/eliminar un socio con clic derecho desde la tabla.
- ✅ Respaldo de la base de datos (el dueño puede guardar y restaurar una copia del archivo único de la base desde Reportes, con confirmación antes de restaurar).
- ✅ Licencia por equipo (ver "Protección contra copiado" arriba).
- ⬜ Check-in diario (registrar quién entrenó hoy).
- ⬜ Recordatorios automáticos antes del vencimiento — evaluado por email (gratis, viable con el sistema actual de una sola computadora) vs. WhatsApp/SMS (requiere una API de pago de un proveedor tipo Twilio y registro de negocio).

**Fase 3 — Crecimiento (opcional, a futuro)**
Si el gimnasio suma sucursales o varias computadoras necesitan ver los mismos datos, SQLite deja de alcanzar (está pensado para un solo programa accediendo al archivo a la vez). El camino ahí sería migrar a un motor de base de datos en red (por ejemplo PostgreSQL, en un servidor propio o en la nube) — implica más trabajo que en el plan original, porque ahora habría que migrar de motor además de la conexión, pero la arquitectura en capas del proyecto está pensada justamente para que ese cambio quede acotado a la capa de DAO.

## Antes de vender el sistema a un cliente real

Más allá de que el MVP funciona de punta a punta, hay puntos a resolver antes de considerarlo listo para un cliente que paga:

1. ⬜ **Probarlo en una computadora realmente limpia** (sin Java, NetBeans ni nada instalado de antes) — todo lo probado hasta ahora fue en la máquina de desarrollo. Esto incluye probar el flujo de activación de licencia de punta a punta (ver arriba) en esa máquina limpia.
2. ✅ **Respaldo de datos** — hecho (ver Fase 2).
3. ⬜ **Definir cómo llegan las actualizaciones** al dueño si más adelante se corrige un bug o se agrega una función (hoy implica reinstalar a mano; como la licencia vive aparte de los archivos del programa, una actualización no la hace perder — ver "Protección contra copiado").
4. ⬜ **Letra chica del negocio** (soporte, responsabilidad sobre pérdida de datos, etc.) — no es código, pero conviene dejarlo claro con el cliente antes de cobrar.

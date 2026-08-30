# Sistema de Gestión de Gimnasio

MVP de escritorio en Java (JavaFX) + SQLite para reemplazar el cuaderno de
socios. Registro de socios, control de pagos y vencimientos, alertas y
reportes básicos.

## Requisitos

- JDK 17 o superior.
- Maven 3.8+.
- Nada más — la base de datos es un solo archivo que la aplicación crea
  sola la primera vez que se abre, no hay que instalar ningún motor de
  base de datos aparte.

## 1. Correr la aplicación

```bash
mvn clean javafx:run
```

Se abre la ventana principal con el menú lateral (Dashboard, Socios,
Alertas, Reportes). La primera vez que se ejecuta, se crea el archivo
`gimnasio.db` (con las tablas y dos planes de ejemplo) en la carpeta de
datos del usuario:

- Windows: `%APPDATA%\GimnasioApp\gimnasio.db`
- Otros sistemas: `~/.gimnasio-app/gimnasio.db`

## 2. Correr las pruebas

```bash
mvn test
```

Verifica la regla de negocio del cálculo de estado de cuota (al día /
por vencer / vencido).

## Estructura del proyecto

```
src/main/java/com/gimnasio/
├── modelo/        → Plan, Socio, Pago, EstadoCuota, SocioConEstado
├── dao/            → acceso a datos (JDBC contra SQLite)
├── servicio/       → reglas de negocio (SocioServicio, ReporteServicio)
├── controlador/    → un controlador por pantalla
└── MainApp.java    → punto de entrada

src/main/resources/
├── fxml/           → una pantalla por archivo
├── styles/app.css  → estilos de toda la app
└── db/             → schema.sql (se corre solo, en el primer arranque)
```

## Empaquetar un instalador para el dueño del gimnasio

Con el JDK 17 y WiX Toolset v3.11 instalados en esta computadora (no en
la del dueño), un solo comando compila, junta las dependencias y genera
el instalador de Windows:

```bash
mvn clean package
```

(también se puede correr desde NetBeans: botón derecho sobre el
proyecto → Run Maven → Goals... → `clean package`)

El instalador queda en `target/installer/Gimnasio-1.0.exe`. Es el único
archivo que hay que llevarle al dueño del gimnasio: lo instala con el
asistente normal de Windows y le queda un ícono en el Escritorio/Menú
Inicio. No necesita instalar Java ni ninguna base de datos aparte — todo
viene incluido en el instalador.

## Control de versiones

El proyecto vive en un repositorio git privado (`Developyz/GimnasioApp`
en GitHub). Flujo simple, pensado para un solo desarrollador:

- **Un commit por cambio significativo** (una función nueva, un fix, un
  ajuste de diseño), con un mensaje que explique qué cambió y por qué —
  no `"cambios"` o `"fix"` a secas. Los commits chicos y frecuentes
  valen más que uno gigante de vez en cuando: si algo se rompe, es
  mucho más fácil encontrar en qué commit pasó.
- **Una etiqueta (`tag`) cada vez que una versión sale de verdad a un
  cliente** — no en cada commit, solo cuando se le entrega un
  instalador nuevo a algún gimnasio. Así queda trazable qué versión
  tiene instalada cada uno, y se puede volver atrás a esa versión
  exacta si hace falta:

  ```bash
  git tag -a v1.0 -m "Primera entrega: MVP completo + licencia por equipo"
  git push origin v1.0
  ```

  La siguiente entrega (aunque sea un fix chico) sería `v1.1`, la que
  le sigue `v1.2`, etc. — no hace falta un esquema más elaborado que
  ese mientras el sistema se venda a un cliente a la vez.
- **Junto con cada tag, subir también `version.instalador` en `pom.xml`**
  (ej. para el tag `v1.1`, `version.instalador` pasa a `1.1.0`) — es la
  versión que ve Windows en el instalador, separada de `<version>` porque
  esa cambia seguido durante el desarrollo. Ver "Cómo actualizar una
  instalación existente" más abajo para por qué importa que las dos
  cosas suban juntas.
- **Qué nunca se commitea** (ya cubierto por `.gitignore`, pero para
  tenerlo claro): `target/` (se regenera solo con `mvn clean package`),
  `instalador/` (los instaladores de terceros que se bajan a mano en
  esta compu), archivos que quedan de probar la app (exportaciones de
  Excel/PDF), y sobre todo `herramientas-dueno/clave-privada-NO-COMPARTIR.pem`
  — quien tenga esa clave puede generar licencias válidas para
  cualquier computadora, así que jamás debe llegar a un repositorio,
  ni siquiera uno privado.

## Cómo actualizar una instalación existente

Cuando se corrige un bug o se agrega algo y hay que llevarle un
instalador nuevo a un cliente que ya tiene el programa instalado:

1. Subir `version.instalador` en `pom.xml` (ver arriba) y armar el tag
   correspondiente.
2. Generar el instalador nuevo (`mvn clean package`) y pasarlo con un
   pendrive, como siempre.
3. Correrlo en la computadora del cliente **sin desinstalar nada
   antes** — gracias al `winUpgradeUuid` fijo del `pom.xml`, Windows
   reconoce que es una actualización del mismo programa y reemplaza la
   versión vieja solo.

**No hace falta tocar la base de datos para nada de esto.** `gimnasio.db`
y `licencia.lic` viven en la carpeta de datos de Windows del usuario
(`%APPDATA%\GimnasioApp\`, ver `ConexionDB.java`), separada por completo
de la carpeta donde se instala el programa — el instalador nunca la toca,
así que los clientes, pagos y la licencia quedan tal cual estaban después
de actualizar. El botón de "Hacer copia de seguridad" es para otra cosa
(protegerse de que falle la computadora), no un paso necesario de este
flujo — aunque nunca está de más hacer una antes, por las dudas.

Única salvedad: si el fix necesita cambiar la estructura de la base
(una columna o tabla nueva), `db/schema.sql` no alcanza — ese archivo
solo corre en una base vacía. Hay que agregar la migración a mano en
`ConexionDB.asegurarTablasNuevas()` (ya hay un ejemplo ahí, la tabla
`credencial_dueno`), si no la base vieja del cliente se queda con la
estructura anterior.

## Notas

- El estado de cada cuota (al día / por vencer / vencido) se calcula en
  el momento a partir de la fecha de vencimiento del último pago; nunca
  se guarda en la base, así nunca queda desactualizado.
- "Por vencer" son los socios a 7 días o menos de su vencimiento.
- Registrar un pago nuevo siempre calcula el vencimiento como
  `hoy + duración del plan` (no se acumula sobre el vencimiento anterior).

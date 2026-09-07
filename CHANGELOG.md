# Registro de mejoras

Este archivo anota cada mejora interna del sistema (fecha + qué cambió y
por qué), sin importar si todavía salió o no a un gimnasio real.

No reemplaza las reglas de versionado del `README.md`: el número de
`pom.xml` y las etiquetas (`git tag`) siguen subiendo **solo** cuando se
le entrega un instalador nuevo a un cliente real. Este archivo es el
historial de todo lo demás — el trabajo entre una entrega y la siguiente.

Los commits de cada mejora tienen el detalle técnico completo
(`git log`); acá va un resumen en criollo de qué cambió, pensado para
repasar rápido qué se hizo sin tener que leer diffs.

## Sin publicar (versión de trabajo actual: 2.8-SNAPSHOT)

### 07/09/2026 — Botón "Registrar" cortado en Registrar pago
Dan reportó que el botón se veía como "Regist..." en vez de
"Registrar". No tenía un ancho propio, así que cuando los otros cuatro
campos de esa fila (Plan/Monto/Meses/Método) ya ocupaban casi todo el
ancho de la ventana, JavaFX lo terminaba comprimiendo por debajo de lo
que su texto necesitaba. Se le fijó un ancho mínimo/preferido (115px,
de sobra para "Registrar") y se recortó un poco Monto/Meses/Método
(tenían más aire del que usan) para que toda la fila entre sin apretar
nada. Verificado con una vista previa de la fila a escala antes de
tocar el FXML.

### 07/09/2026 — Paleta gris azulado en vez de negro
Dan vio la ventana de "Editar plan" y pidió cambiar el negro: "siento
que no tiene tanta armonía con el molde". Bocetadas dos alternativas
sobre esa misma ventana en dialogo-planes-colores-boceto.html
(gris grafito vs. gris azulado); eligió la de gris azulado.

Como el negro no era algo puntual de ese diálogo sino la paleta de toda
la app (`.root` en app.css, la migración a colores con nombre que ya
existía), el cambio se hizo ahí: se recalcularon los 16 tonos de la
"escala de superficies" completa (nav, fondo de pantallas, tarjetas,
tabla, bordes, estados de hover) con una transformación de luminosidad
calibrada contra los 3 tonos que Dan vio y aprobó en el boceto, para
que todo suba de tono parejo — verificado con una segunda vista previa
(nav + tabla + botones juntos, no solo el diálogo) antes de tocar
app.css. Los colores semánticos (amarillo de marca, pills de estado
Vencido/Al día/Por vencer) no se tocaron.

### 07/09/2026 — Pantalla de Planes y precios (el ítem más grande de la auditoría)
Hasta ahora, la única forma de crear o cambiar un plan era entrando a mano
a la base de datos con una herramienta externa — el propio Plan de Diseño
decía que "el dueño puede cambiar los planes sin tocar código", pero en
los hechos no podía. Bocetado en planes-boceto.html antes de tocar
código; Dan aprobó el boceto y se implementó tal cual:

- **Nueva pantalla "Planes y precios"**, en Configuración → Administrar
  (se abre como ventana modal, igual que "Nuevo cliente"). Lista todos
  los planes en una tabla (Nombre, Precio, Duración, Estado, Acciones),
  con botón "+ Nuevo plan" y, por fila, "Editar" y "Inactivar"/"Reactivar".
  Reutiliza el estilo de tabla de Clientes y la pill Activo/Inactivo que
  ya existía (`CeldaEstadoCliente`) — nada de componentes nuevos.
- **"Inactivar" en vez de borrar**, mismo criterio que ya se usa con los
  socios: `planes.activo` (nueva columna, migración automática para
  bases existentes). Un plan inactivo desaparece de los combos para
  elegir en un cliente o pago nuevo, pero los clientes y pagos que ya lo
  tenían asignado no se tocan — nunca se rompe la referencia histórica
  de un pago viejo con el plan con el que se cobró.
- **Cuidado con "el cliente que ya tenía un plan retirado":** al abrir
  "Actualizar datos" de un cliente con un plan ya inactivo, ese plan se
  sigue mostrando seleccionado (se agrega al combo aparte si hace
  falta) — si no, editar cualquier dato del cliente iba a obligar a
  cambiarle el plan de paso. En cambio, al registrar un pago NUEVO para
  ese mismo cliente, el combo no lo pre-selecciona — tiene que elegirse
  un plan activo a propósito, que es lo que corresponde para un cobro
  nuevo.
- Capa nueva: `PlanServicio` (alta, edición, inactivar/reactivar, con
  validación de nombre/precio/duración) y los métodos que le faltaban a
  `PlanDAO` (`listarActivos`, `insertar`, `actualizar`, `cambiarActivo`).

### 07/09/2026 — Arreglo de bug visual en el PDF del reporte mensual
Dan reportó que el reporte mensual (el rediseño de más arriba) se veía
mal: el borde derecho de las tablas quedaba "cortado" y el nombre del
sistema era muy largo. Encontrado el bug real con una reproducción en
Python fuera del proyecto (no hay compilador Java disponible en este
entorno) antes de tocar el código:

- **Texto pegado al borde de la tabla.** En `dibujarFilaTabla`, el
  padding derecho de las columnas alineadas a la derecha (Monto,
  Variación, Cantidad) se calculaba mal: arrastraba el mismo "+6" del
  margen izquierdo y lo volvía a restar al alinear, así que el margen
  neto terminaba en cero. En la última columna eso coincide justo con
  el borde de la tabla/página, así que letras como la "n" de
  "Variación" o la "d" de "Cantidad" quedaban pegadas al límite del
  recuadro negro y se veían "cortadas". Ahora cada columna calcula su
  propio borde real y aplica el padding una sola vez (8pt a la
  izquierda, 10pt a la derecha).
- **Nombre del sistema acortado.** "Sistema de Gestión de Gimnasio" (en
  el encabezado y en el pie del PDF) pasó a "Gimnasio" — más corto y
  dentro del estilo del resto de la app.

- **Texto pegado a la línea de arriba de cada fila.** El "+14" fijo que
  ubicaba verticalmente el texto dentro de cada fila dejaba menos de 1pt
  de aire entre la línea separadora y la parte de arriba de las letras
  (mucho más notorio en las filas grises — "Mes anterior", "Inactivos" —
  que en las negras). Se reemplazó por un cálculo que centra el texto de
  verdad usando el alto de mayúsculas y el descendente reales de la
  fuente, en vez de otro número fijo a ojo.

### 07/09/2026 — Cuatro mejoras de la auditoría de integridad y reglas de negocio
Se aplicaron cuatro de los hallazgos de la auditoría (`claude/auditoria-integridad-y-reglas-de-negocio.md`),
sin tocar todavía el ítem más grande (pantalla de planes) ni los dos
"baratos para más adelante" (umbral de días, métodos de pago en tabla):

- **Nombre del plan fijo en cada pago.** `pagos` ahora guarda
  `plan_nombre` en el momento de cobrar (no solo `plan_id`), así el
  historial no cambiaría de nombre retroactivamente si el día de mañana
  se puede renombrar un plan desde una pantalla de administración.
  Las columnas "Plan" del historial (Registrar pago y Ficha de cliente)
  ahora muestran ese valor guardado, y solo recurren al mapa "en vivo"
  para pagos viejos que no lo tienen.
- **Corregir un pago ya no pisa el dato original en silencio.** Antes de
  aplicar una corrección (fecha, monto, vencimiento o método), se guarda
  una fila en la nueva tabla `correcciones_pago` con los valores de
  antes — no es una auditoría completa (no distingue usuarios, el
  sistema no los tiene todavía), pero alcanza para no perder el dato si
  alguna vez hay que reconstruir qué pasó con un pago.
- **Eliminar un cliente ya no borra su historial de pagos.** `SocioDAO.eliminar()`
  pasó de un `DELETE` con cascada a una baja lógica (`socios.eliminado`):
  el cliente deja de aparecer en los listados, pero sus pagos siguen en
  la base. El texto de confirmación se actualizó para no prometer algo
  que ya no es cierto ("se borra todo su historial").
- **Restaurar una copia de seguridad ahora se cuida sola.** `RespaldoServicio.restaurarCopia()`
  valida que el archivo elegido sea realmente una base de este sistema
  (chequea que tenga la tabla de clientes) antes de tocar nada, y de
  paso guarda automáticamente una copia de la base actual
  (`gimnasio.antes-de-restaurar-<fecha-hora>.db`, al lado de la base)
  por si el archivo elegido resulta ser el incorrecto.
- **No se puede abrir el programa dos veces en la misma computadora.**
  Nuevo `InstanciaUnicaServicio`: un `FileLock` sobre un archivo chico en
  la carpeta de datos evita que una segunda instancia llegue a abrir
  ventana — muestra un aviso y se cierra. No trae al frente la ventana
  de la instancia que ya está abierta (eso pediría que las dos hablen
  entre sí, ej. con un socket local); solo evita la segunda copia.

### 07/09/2026 — Pantalla de Configuración (saca "cambiar contraseña" del rincón de Reportes)
"Cambiar contraseña del dueño" vivía como un link suelto arriba a la
derecha de Reportes, sin relación con el resto de esa pantalla (Dan:
"queda muy feo"). Se armó un boceto (`configuracion-boceto.html`) antes
de tocar código y se implementó: nueva pantalla **Configuración**, con
su propio ícono de tuerca en el menú lateral (separado del resto con
una línea, como Windows/Mac separan ajustes del resto del menú),
sección del dueño igual que Panel de control y Reportes. Reusa el
mismo componente de "lista de acciones" que ya tenía Reportes.

De paso, la pantalla ya nace con dos filas más (deshabilitadas,
marcadas "Próximamente"): "Planes y precios" y "Días para avisar
vencimiento" — no están implementadas, son los dos items de más peso
que salieron de la auditoría de integridad y reglas de negocio. La
idea es que cuando se construyan, no haga falta rediseñar esta
pantalla de nuevo, solo activar esas filas.

Nuevo `ConfiguracionController` (`configuracion.fxml`); `MainShellController`
suma `mostrarConfiguracion()`; `ReportesController` perdió
`cambiarPassword()` (se mudó). Nuevas clases CSS: `.nav-separador`,
`.fila-accion-proxima`, `.pill-proximamente`.

### 07/09/2026 — Reporte mensual (PDF) rediseñado
El PDF de "Reporte mensual" (Reportes → Exportar PDF) era un título y
cuatro líneas de texto plano, sin tabla ni ninguna estructura — se veía
mal para entregarle algo así a un dueño de negocio. Antes de tocar
código se armó un boceto con dos direcciones
(`reporte-mensual-boceto.html`, no forma parte del repo) y se eligió la
de tabla. Ahora el PDF tiene: encabezado con el período ("Agosto 2026"),
una tabla de Ingresos (mes actual resaltado, con la variación porcentual
contra el mes anterior en verde/rojo — dato nuevo, antes no se
calculaba), una tabla de Clientes (activos/inactivos), y un pie de
página con la fecha y hora exacta de generación. Nuevo
`Fechas.formatearMes(YearMonth)` para el nombre del mes en español
("Agosto 2026"). `exportarReportePdf(...)` ahora recibe también el
período (`YearMonth`) — cambia su firma.

### 07/09/2026 — ADR de facturación: costo y la restricción de que el programa es local
Adenda al ADR-001 (`docs/adr/ADR-001-facturacion-electronica.md`), sin
tocar código todavía. Quedó documentado: cuánto cuesta cada opción (A
gratis, B con costo recurrente a partir de cierto volumen que hay que
decidir quién paga, C sin costo de terceros pero con mucho más tiempo de
desarrollo), y que emitir factura (Opciones B o C) no obliga a que TODO
el programa dependa de internet — sólo el momento puntual de "Emitir
factura" necesitaría conexión, el resto sigue 100% local como hoy. Falta
un solo dato para cerrar la decisión: si la computadora del gimnasio
puede conectarse a internet aunque sea de vez en cuando, o si el lugar
no tiene forma de conectarse nunca (en ese caso la Opción A es la única
viable).

### 31/08/2026 — Contraseña olvidada, y cambiarla sabiendo la actual
Panel de control y Reportes piden una contraseña, pero hasta ahora no
había forma de cambiarla ni de recuperarla si se olvidaba — quedaba
trabado para siempre. Dos agregados:

- **"Cambiar contraseña del dueño"** (link nuevo en Reportes): pide la
  actual para confirmar identidad y deja poner una nueva. Self-service,
  no depende de mí.
- **"¿Olvidaste tu contraseña?"** (link nuevo en el diálogo de acceso):
  como el programa no tiene servidor ni email, funciona igual que la
  licencia por equipo — muestra el mismo ID de equipo, el cliente me lo
  pasa, yo le genero un código firmado con la misma clave privada
  (`herramientas-dueno/RestablecerAcceso.java`, hermano de
  `GenerarLicencia.java`) atado a esa computadora puntual, y al cargarlo
  el programa borra la contraseña anterior y lo deja elegir una nueva.
  Nuevo servicio `RestablecimientoAccesoServicio` + `CredencialDAO.borrar()`.
  Documentado en `herramientas-dueno/LEEME-LICENCIAS.md`.


### 31/08/2026 — Reportes se achica a solo exportar/respaldo; Panel de control junta todos los números
Reportes tenía tarjetas con Ingresos mes actual/anterior y Clientes
activos/inactivos, y Panel de control tenía las suyas propias (Clientes
activos otra vez, Cuotas por vencer, Ingresos del mes) — el mismo dato
("Clientes activos") repetido en dos pantallas, y las cifras de plata
partidas entre las dos. Ahora Reportes queda solo con la lista de
Excel/PDF/copia de seguridad (ese cálculo de ingresos/activos/inactivos
se sigue haciendo ahí porque el PDF de "Reporte mensual" lo necesita,
solo que ya no se muestra como tarjetas). Panel de control pasa a tener
las cinco cifras sin repetir ninguna: Clientes activos, Clientes
inactivos, Cuotas por vencer, Ingresos mes anterior e Ingresos mes
actual. Las tarjetas de ingresos van una al lado de la otra en el orden
en que pasa el tiempo (anterior a la izquierda, actual a la derecha),
pero para que no se lean como gemelas la de mes anterior se apaga (borde
punteado, número gris) y la de mes actual se resalta (borde y sombra
amarilla). De paso la fila de tarjetas pasa de HBox a FlowPane para que
se acomoden en una segunda fila si la ventana no es lo bastante ancha,
en vez de recortarse. Bocetos y las dos propuestas evaluadas (se eligió
la Propuesta A) en `panel-reportes-boceto.html`.


### 31/08/2026 — Bug crítico: el programa no abría más (crash al iniciar)
Al correr el programa por primera vez después del fix de "cambiar de plan"
(entrada anterior), tiraba un crash apenas arrancaba. Eran dos bugs
encadenados:

1. La migración automática que agrega la columna `pagos.plan_id` en bases
   que ya existían usaba `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`, pero
   SQLite no soporta esa cláusula en `ADD COLUMN` (existe en
   Postgres/MySQL, no en SQLite) — daba un error de sintaxis SQL en
   *cada* conexión a una base ya creada, y por lo tanto ninguna pantalla
   que necesitara leer `pagos` podía funcionar. Se corrigió preguntando
   antes con `PRAGMA table_info(pagos)` si la columna ya existe, y
   agregándola solo si falta (`ConexionDB.asegurarTablasNuevas`).
2. Ese error de base de datos, al intentar mostrarse en un cartel de
   error, encontró un segundo bug: `Dialogos.aplicarDueno()` asocia todo
   diálogo a la ventana principal como "dueña", pero no revisaba que esa
   ventana ya tuviera una `Scene` asignada — algo que todavía no pasa si
   el error ocurre mientras se carga la primerísima pantalla, antes de
   que `MainApp` termine de armar la ventana. Eso tiraba una
   `NullPointerException` que tapaba el error real de la base de datos
   con un crash mucho más confuso. Ahora `aplicarDueno()` se salta la
   asociación en ese caso puntual, así el cartel de error se alcanza a
   mostrar igual.


### 30/08/2026 — Bug: cambiar de plan al cobrar no actualizaba el plan del cliente
Si un cliente pasaba a otro plan eligiéndolo en el combo de "Registrar
pago" (en vez de en "Actualizar datos"), el listado de Clientes seguía
mostrando el plan viejo — `registrarPago()` usaba el plan elegido solo
para calcular el vencimiento, nunca actualizaba `socios.plan_id`. Ahora
sí lo sincroniza. De paso, `pagos` suma una columna `plan_id` (con
migración automática para bases que ya existen) para que el historial no
pierda de vista con qué plan se hizo cada pago anterior, aunque el
cliente cambie de plan después — se agregó una columna "Plan" al
historial de pagos, tanto en "Registrar pago" como en "Ficha de cliente".

### 30/08/2026 — El instalador ya puede actualizar sin desinstalar
Se agregó un `winUpgradeUuid` fijo en el `pom.xml` (generado una sola vez,
nunca se vuelve a tocar) para que Windows reconozca un instalador nuevo
como una actualización del mismo programa, en vez de tratarlo como uno
aparte. Se suma también `version.instalador`, una property separada de
`<version>` porque esa cambia seguido durante el desarrollo y jpackage
necesita un número limpio (X.Y.Z). No hace falta tocar la base de datos
para actualizar: `gimnasio.db` y `licencia.lic` viven en `%APPDATA%`,
fuera de la carpeta de instalación. Queda documentado el paso a paso en
el README ("Cómo actualizar una instalación existente") y se cerró el
pendiente correspondiente en `docs/plan-de-ventas.md`.

### 30/08/2026 — Registrar pago: el botón salía como "Registra..."
Plan + Monto + Meses + Método + el botón, todos en una sola fila, no
entraban en los 700px de la ventana — el botón era el que terminaba
achicándose, con "..." en vez del texto completo. Se acortó el texto de
"Registrar pago" a "Registrar" (pedido explícito) y se ensanchó la
ventana de 700 a 780px para que sobre margen de verdad.

### 30/08/2026 — Menú lateral: el texto desaparecía al pasar el mouse por el ítem activo
Bug de CSS: `.nav-boton:hover` pintaba el texto de amarillo (pensado para
los ítems inactivos) y le ganaba en especificidad al texto oscuro de
`.nav-boton-activo` — resultado, texto amarillo sobre fondo amarillo,
invisible, justo al pasar el mouse por la pantalla en la que ya estás
parado. Se fijó el texto oscuro también para el estado activo+hover.

### 30/08/2026 — Reportes: Excel/PDF/copia de seguridad en filas de lista (Propuesta B)
Antes "Exportar clientes a Excel" y "Exportar a PDF" compartían fila con el
título "Reportes", y "Copia de seguridad" quedaba en su propio bloque más
abajo, sin explicar qué trae cada exportación. Las tres pasan a ser filas
de una lista, cada una con etiqueta (EXCEL / PDF / COPIA DE SEGURIDAD),
título y una línea de descripción, con el botón a la derecha — se eligió
entre dos bocetos (reportes-boceto.html) y quedó la de filas de lista, no
la de tarjetas cuadradas. El aviso de que "Restaurar" no se puede deshacer
ahora también se ve en la pantalla, no solo en el diálogo de confirmación.
No cambia ningún comportamiento, solo el acomodo visual.

### 30/08/2026 — El número del spinner "Meses" quedaba tapado
En "Registrar pago" y "Nuevo cliente" el Spinner de Meses era demasiado
angosto (75px) para el cuadro de texto más las flechitas de subir/bajar
con el padding que usan los campos de la app — el número quedaba pegado
al borde. Se ensanchó a 95px en las dos pantallas; no cambia el rango
(sigue de 1 a 24 meses).

### 30/08/2026 — Ventana principal: deja de "maximizar" y ocupa el área visible a mano
El fix anterior (declarar la ventana principal como "dueña" de los diálogos
con initOwner) redujo el saltito al abrir "Nuevo cliente" u otros diálogos,
pero no lo sacó del todo — confirmado probando con `mvn clean javafx:run`.
Como siguiente paso ya previsto, se dejó de usar `setMaximized(true)` (el
estado que Windows recalcula al cambiar el foco a una ventana hija) y en su
lugar la ventana ocupa directamente el área visible de la pantalla
(`Screen.getPrimary().getVisualBounds()`) — se ve igual, pero sin pasar por
ese estado. **Falta confirmar en Windows si esto lo resuelve.**

### 30/08/2026 — Acciones por fila en Clientes + columna "Estado del cliente"
Los botones "Actualizar datos" y "Registrar pago" dejaron de vivir en una
columna fija al costado de la tabla de Clientes (deshabilitada la mayor
parte del tiempo, sin selección) y pasaron a botones directos en cada
fila, en una columna "Acciones" — un clic sobre la fila que corresponde,
sin tener que seleccionarla antes. Se agregó también una columna "Estado
del cliente" en la tabla. "Ver ficha" y "Eliminar cliente" se quedan
donde ya estaban: el menú de clic derecho de la fila.

### 30/08/2026 — Exportar a Excel se mueve de Clientes a Reportes
El botón "Exportar a Excel" salió de la pantalla de Clientes (donde
cualquier empleado podía tocarlo) y pasó a la pantalla de Reportes,
junto al resto de las exportaciones — porque el listado incluye datos
personales de todos los socios (C.I., teléfono, email), y eso solo
tiene sentido detrás de la contraseña del dueño.

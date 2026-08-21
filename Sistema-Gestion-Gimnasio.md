# Sistema de Gestión de Gimnasio — Plan de Diseño

## Objetivo

Reemplazar el cuaderno de anotaciones por una aplicación de escritorio en Java que corre en la computadora de recepción. La idea no es solo "digitalizar" la lista de socios, sino darle a quien atiende el mostrador cosas que un cuaderno no puede: saber en un vistazo quién está al día, quién vence esta semana, y cuánto entró de plata este mes, sin tener que revisar página por página.

## Alcance de la primera versión (MVP)

La primera versión se enfoca en cuatro capacidades, elegidas porque son las que más dolor le sacan al día a día de la recepción:

1. **Registro de socios** — alta, edición y búsqueda de la ficha de cada persona.
2. **Control de pagos y vencimientos** — cada pago registrado calcula automáticamente la próxima fecha de vencimiento según el plan.
3. **Alertas de cuotas por vencer** — una vista que agrupa a los socios por estado (al día, por vencer, vencido) sin que nadie tenga que hacer la cuenta a mano.
4. **Reportes básicos** — ingresos del mes y cantidad de socios activos/inactivos, para que el dueño pueda ver de un pantallazo cómo viene el negocio.

Quedan fuera de esta primera versión (pero están contempladas para más adelante): check-in diario, múltiples usuarios/computadoras, y exportación a Excel/PDF. Se detallan en el roadmap más abajo.

## Stack tecnológico

| Componente | Elección | Por qué |
|---|---|---|
| Lenguaje | Java 17+ | Pedido explícito, y es un buen fit para una app de escritorio robusta. |
| Interfaz | JavaFX (con FXML) | Es el framework de escritorio moderno estándar en Java; permite separar diseño de lógica. |
| Base de datos | PostgreSQL (instalado localmente en la PC de recepción) | Preferencia y experiencia previa con Postgres. Requiere instalar el servicio una sola vez en la PC, pero deja el sistema listo para pasar a un servidor en red el día de mañana sin migrar de motor. |
| Acceso a datos | JDBC directo (driver `org.postgresql:postgresql`, sin ORM) | El modelo de datos es chico (3-4 tablas); un ORM agregaría complejidad sin necesidad real. |
| Build / dependencias | Maven | Estándar, buena integración con JavaFX y con el empaquetado final (.exe / .jar). |

Con esta combinación, la app en sí sigue siendo un ejecutable liviano que se abre con doble clic. Lo único que hay que instalar una vez en la PC es el servicio de PostgreSQL (instalador estándar de Postgres, corriendo en `localhost`); una vez instalado, el uso diario no depende de internet.

## Arquitectura

La aplicación se organiza en capas para que la lógica de negocio (cálculo de vencimientos, reglas de alertas) no quede mezclada con las pantallas:

```mermaid
graph TD
    A["Vista (JavaFX / FXML)<br/>Pantallas: Dashboard, Socios, Ficha, Alertas, Reportes"] --> B["Controladores<br/>Responden a clicks y cargan datos en pantalla"]
    B --> C["Servicios<br/>Reglas de negocio: estado de cuota, cálculo de vencimiento"]
    C --> D["DAO (Data Access Objects)<br/>Consultas SQL a la base"]
    D --> E[("PostgreSQL<br/>gimnasio_db (local)")]
```

Esta separación es lo que va a permitir, más adelante, pasar de "una sola computadora" a "varias computadoras en red" simplemente apuntando la cadena de conexión a un servidor Postgres compartido en vez de `localhost` — sin tocar pantallas, reglas de negocio, ni cambiar de motor de base de datos.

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
        string dni
        string telefono
        string email
        date fecha_alta
        int plan_id FK
        string estado
    }
    PAGOS {
        int id PK
        int socio_id FK
        date fecha_pago
        numeric monto
        date fecha_vencimiento
        string metodo_pago
    }
```

**Planes**: define los productos que vende el gimnasio (ej. "Mensual musculación", "Mensual funcional + musculación"), con su precio y duración en días. Esto evita hardcodear precios y permite que el dueño los cambie sin tocar código.

**Socios**: la ficha de cada persona. El campo `estado` (activo / inactivo) se puede dar de baja manualmente sin borrar el historial.

**Pagos**: cada vez que un socio paga la cuota, se genera un registro acá. La `fecha_vencimiento` se calcula automáticamente como `fecha_pago + duración del plan`, y es la que alimenta las alertas y el dashboard.

## Pantallas principales

**Dashboard (pantalla de inicio)**: lo primero que ve la recepcionista al abrir el programa. Muestra tres números grandes — socios activos, cuotas por vencer esta semana, ingresos del mes — y una lista corta de los próximos vencimientos.

**Listado de socios**: tabla con búsqueda instantánea por nombre o DNI, y un color de fondo por fila según el estado de la cuota (verde = al día, amarillo = por vencer, rojo = vencido), para no tener que abrir cada ficha para saber cómo está.

**Ficha de socio**: datos personales, plan contratado, historial completo de pagos, y un botón "Registrar pago" que carga el pago de este mes y recalcula el vencimiento en un clic.

**Alertas de vencimiento**: vista filtrada que junta a todos los socios por vencer o vencidos, pensada para que la recepcionista la revise al empezar el turno y sepa a quién avisar.

**Reportes**: ingresos del mes actual comparado con el anterior, y cantidad de socios activos vs. inactivos, en un formato simple (no hace falta un gráfico complejo para la v1).

## Reglas de negocio: cómo se calculan los vencimientos

Cuando se registra un pago, el sistema suma la duración del plan a la fecha de pago para obtener la fecha de vencimiento. A partir de ahí, cada socio cae en uno de tres estados, calculados en el momento (no se guardan en la base, para que nunca queden desactualizados):

- **Al día**: faltan más de 7 días para el vencimiento.
- **Por vencer**: quedan 7 días o menos.
- **Vencido**: la fecha de vencimiento ya pasó.

Este cálculo vive en la capa de Servicios (no en la Vista ni en el DAO), así que el mismo criterio se puede reusar en el dashboard, en el listado y en las alertas sin duplicar lógica.

## Estructura del proyecto (paquetes Java)

```
gimnasio-app/
├── src/main/java/com/gimnasio/
│   ├── modelo/          → Socio, Plan, Pago (clases de datos)
│   ├── dao/             → SocioDAO, PlanDAO, PagoDAO (consultas SQL)
│   ├── servicio/        → SocioServicio (reglas de negocio, cálculo de estado)
│   ├── controlador/     → controladores de cada pantalla (uno por FXML)
│   └── Main.java        → punto de entrada de la app JavaFX
├── src/main/resources/
│   ├── fxml/            → dashboard.fxml, socios.fxml, ficha.fxml, alertas.fxml, reportes.fxml
│   └── db/              → script de creación de la base (schema.sql)
└── pom.xml
```

## Instalación y distribución: qué ve el dueño

Tu idea es correcta en el fondo: el dueño o la recepcionista nunca van a ver código, terminal, ni la base de datos. Lo único con lo que interactúan es un programa que se abre con un clic, como cualquier otro programa de Windows. Dos precisiones sobre cómo se llega a eso:

**No entregamos un `.jar` suelto, sino un instalador nativo.** Un `.jar` a secas necesita que esa PC tenga Java instalado, y si se abre con doble clic sin más, a veces aparece de fondo una consola negra — mala primera impresión para alguien no técnico. En vez de eso, se empaqueta con `jpackage` (herramienta que viene con el JDK) para generar un instalador `.exe`/`.msi` de Windows que ya incluye el motor de Java adentro. El resultado es un ícono normal en el escritorio, sin ventana de consola, sin depender de que la PC tenga Java instalado de antes.

**PostgreSQL es la única pieza "extra" en esa PC, pero queda invisible para el dueño.** Al elegir Postgres en vez de SQLite, hay un componente más allá del programa en sí: el servicio de base de datos tiene que estar instalado y corriendo en esa computadora. Eso lo instalamos y configuramos nosotros una sola vez, como parte de la puesta en marcha inicial. A partir de ahí corre solo en segundo plano como un servicio de Windows — arranca junto con la PC, y el dueño nunca lo ve ni lo toca. Día a día, lo único que abre es el ícono del programa.

En resumen: lo único que el dueño ve y usa es el programa (primero el instalador, después el ícono ya instalado). Todo lo demás —código, base de datos, consultas— queda completamente atrás de escena.

## Roadmap

**Fase 1 — MVP (esto es lo que se construye primero)**
Registro de socios, control de pagos y vencimientos, alertas, reportes básicos. Con esto ya el cuaderno queda reemplazado.

**Fase 2 — Comodidades adicionales**
Check-in diario (registrar quién entrenó hoy), respaldo automático de la base de datos, exportar el listado de socios o el reporte mensual a Excel/PDF, recordatorios por WhatsApp o SMS antes del vencimiento.

**Fase 3 — Crecimiento (opcional, a futuro)**
Si el gimnasio suma sucursales o varias computadoras necesitan ver los mismos datos, alcanza con apuntar la conexión a un servidor Postgres compartido (por ejemplo en la nube) en lugar de la instancia local — mismo motor, mismo esquema, misma arquitectura en capas, sin migrar datos entre bases distintas ni rehacer las pantallas.

## Próximos pasos

Con este plan confirmado, el siguiente paso es instalar PostgreSQL localmente en la PC (si todavía no lo tenés), armar el proyecto Java base (Maven + JavaFX + driver de Postgres), crear el script de la base de datos con las tres tablas, y programar primero el flujo de alta de socio + registro de pago, que es el corazón del sistema. Cuando quieras arrancar con eso, seguimos.

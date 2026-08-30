# Mejoras futuras del sistema

Evaluación honesta del estado actual del proyecto: qué ya está a nivel
profesional y qué le falta para ser un producto de software totalmente
robusto, más allá de las pantallas y funciones que ve el usuario.

## Lo que ya está a nivel profesional

- **Arquitectura en capas** (FXML → Controlador → Servicio → DAO →
  Modelo). Es la forma en que se estructura software serio en la
  industria, no es sobre-ingeniería para un proyecto de este tamaño.
- **Tests automatizados reales** — `SocioServicioTest.java` cubre con
  6 casos la regla de negocio más delicada del sistema: el cálculo de
  estado de cuota (al día / por vencer / vencido).
- **Empaquetado serio** — `pom.xml` usa `jpackage` para generar un
  instalador `.exe` de Windows real, que no requiere que el dueño del
  gimnasio tenga Java instalado.
- **Backup y restauración** de la base de datos desde la propia
  aplicación.
- **Exportación a Excel y PDF.**
- **Documentación básica** — `README.md` con instrucciones claras de
  cómo correr y empaquetar el proyecto.
- **Atención a la UX** — tema oscuro consistente en toda la app
  (incluidos los diálogos de alerta), formato de fecha/moneda adaptado
  a Paraguay, valores por defecto pensados para el caso más común.
  Las pantallas de un cliente están separadas por intención (ver ficha
  de solo lectura, actualizar datos, registrar pago) en vez de una
  sola pantalla que mezclaba las tres cosas.
- **Autenticación básica para las secciones sensibles.** Dashboard y
  Reportes piden la contraseña del dueño antes de abrirse; el resto
  del sistema (Clientes, Alertas) queda libre para cualquier empleado.
  La contraseña nunca se guarda en texto plano: se guarda un hash
  SHA-256 con sal (`AutenticacionServicio`, tabla `credencial_dueno`).
- **Protección contra copia no autorizada (licenciamiento).** ✅ Hecho
  (28/08/2026) — `LicenciaServicio` + `DialogoLicencia`. El programa
  no arranca en una computadora sin una licencia firmada válida para
  esa máquina puntual (firma RSA-2048, clave privada guardada fuera
  del proyecto en `herramientas-dueno/`, nunca viaja con el instalador).
  Ver `plan-diseno-sistema.md` → "Protección contra copiado" y
  `herramientas-dueno/LEEME-LICENCIAS.md` para el paso a paso de cómo
  generar una licencia nueva.
- **Control de versiones (git).** ✅ Hecho (29/08/2026) — el proyecto
  quedó inicializado como repositorio git local, con un `.gitignore`
  que cuida especialmente que la clave privada de licencias y los
  archivos de build nunca se suban sin querer. Queda pendiente conectarlo
  a un repositorio remoto en GitHub (ver más abajo).

## Lo que falta para ser production-grade del todo

Ordenado por prioridad real (de más barato/urgente a más opcional):

1. **Conectar el repositorio local a GitHub.** El historial de
   versiones ya existe localmente, pero mientras no tenga un remoto
   configurado, sigue viviendo en un solo lugar sin un backup real
   fuera de esa computadora. Es el paso que falta para que "control de
   versiones" cumpla también la función de respaldo del código, no
   solo la de historial.
2. **Manejo de logs.** Si el sistema falla en la computadora del
   cliente, hoy no queda ningún registro de qué pasó — hay que
   depender de que el dueño explique bien el error. Un archivo de log
   simple (por ejemplo con `java.util.logging`) ahorraría muchas horas
   de soporte a ciegas.
3. **Límite de SQLite como motor de un solo usuario.** Es la elección
   correcta para "una compu, un dueño" (no requiere instalar nada), pero
   SQLite es un archivo local: ninguna otra computadora puede ver esos
   datos en vivo, solo copiarlos.

   Decisión ya tomada (26/08/2026) para cuando llegue el momento: el caso
   real que le importa al dueño es ver los mismos datos desde **otra
   computadora del mismo local** (ej. recepción y oficina, misma red
   WiFi) — no desde el celular ni desde afuera por internet. Eso simplifica
   bastante la solución: un motor cliente-servidor (PostgreSQL) corriendo
   en red local, sin exponer nada a internet, sin depender de conexión
   externa, y sin necesidad de una pantalla web aparte (la misma app de
   escritorio se instala en la segunda compu y apunta a la base por la
   red local). Igual implica trabajo real cuando se encare: reescribir
   `schema.sql` para Postgres (el `AUTOINCREMENT` de SQLite no es igual),
   cambiar el driver JDBC, y revisar que ningún DAO dependa de alguna
   particularidad de SQLite. No es urgente todavía — se guarda acá como
   plan para cuando el negocio lo necesite, no para encarar ahora.
4. **Mecanismo de actualización.** Cada mejora nueva requiere generar
   un instalador y hacerlo llegar a mano. Aceptable para un solo
   cliente; no escala si el sistema se llega a vender a más de un
   gimnasio.

## Próximo paso sugerido

Empezar por el punto 1 (conectar el repo a GitHub) — es diez minutos y
cierra del todo el tema de versiones. Después el punto 2 (logs), que es
el más barato de implementar y el que más protege el soporte día a día.
El punto 3 (Postgres en red local) queda documentado para el día que el
gimnasio realmente tenga una segunda computadora que necesite ver los
mismos datos.

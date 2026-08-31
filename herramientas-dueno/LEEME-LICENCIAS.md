# Cómo funciona la licencia del programa (para vos, Dan)

Esta carpeta es tuya, no del cliente ni del programa. Nada de lo que hay
acá adentro se instala en la computadora del gimnasio: ni `GenerarLicencia.java`
ni `RestablecerAcceso.java` viven en `src/main/java`, así que Maven no los
toca al compilar, y el instalador `.exe` no los incluye.

Esta guía cubre dos herramientas que usan la misma idea (un código firmado
con tu clave privada, atado al ID de una computadora puntual) para dos
problemas distintos:

- **`GenerarLicencia.java`** — activa el programa en una computadora nueva.
- **`RestablecerAcceso.java`** — restablece la contraseña del dueño (Panel
  de control/Reportes) cuando se le olvida. Ver la sección "Contraseña
  olvidada" más abajo.

## La idea en criollo

Cada computadora tiene un "ID de equipo" propio (se calcula solo, a partir
de un identificador que Windows le pone a cada instalación). El programa
no arranca en una computadora hasta que tiene un archivo de licencia
(`.lic`) que:

1. dice para qué ID de equipo es, y
2. está firmado con tu clave privada (`clave-privada-NO-COMPARTIR.pem`).

El programa solo trae adentro la clave **pública** correspondiente, que
sirve para comprobar que una firma es válida, pero no para crear una
nueva. Por eso alguien puede copiar la carpeta entera del programa a otra
computadora y no le va a servir de nada: el ID de equipo de esa otra
máquina es distinto, así que la licencia vieja no valida ahí.

## Paso a paso para activar una computadora nueva

1. **El cliente (o vos, en el momento de instalar) abre el programa.**
   Como todavía no tiene licencia, aparece la pantalla "Activar el
   programa" con un código tipo `A1B2-C3D4-E5F6-1234` y un botón
   "Copiar".
2. **Te pasa (o anotás vos mismo) ese código.**
3. **Corrés el generador desde esta carpeta**, con una terminal (cmd o
   PowerShell) parada en `herramientas-dueno/`:

   ```
   java GenerarLicencia.java A1B2-C3D4-E5F6-1234 licencia-nombre-del-cliente.lic
   ```

   Esto te deja un archivo `licencia-nombre-del-cliente.lic` en la misma
   carpeta. Requiere tener Java 17 o más nuevo instalado en tu propia
   computadora (no en la del cliente) — es el mismo JDK que usás para
   compilar el proyecto.
4. **En la pantalla "Activar el programa" del cliente**, tocás
   "Cargar licencia..." y elegís ese archivo `.lic`. Si el ID coincide
   (va a coincidir, porque lo generaste con el código que te pasó esa
   misma pantalla), el programa queda activado para siempre en esa
   computadora — no vuelve a pedir nada mientras no se reinstale Windows
   ahí.

Como vos hacés las instalaciones en persona (ver `plan-de-ventas.md`), en
la práctica vas a hacer los 4 pasos vos mismo, ahí mismo, sin necesidad de
mandarle nada al cliente por otro lado.

## Contraseña olvidada (o el cliente la quiere cambiar)

Panel de control y Reportes están protegidos con una contraseña que elige
el dueño del gimnasio la primera vez que abre cualquiera de las dos (ver
`DialogoAcceso` en el programa). Dos casos posibles:

**La sabe y la quiere cambiar:** no necesita nada tuyo. Desde Reportes hay
un link "Cambiar contraseña del dueño" que pide la actual y deja poner
una nueva — se resuelve solo, en el momento.

**Se le olvidó:** como el programa no tiene servidor ni email para un
"restablecer por correo", funciona igual que activar una licencia:

1. **El cliente abre el diálogo de acceso** (entrando a Panel de control o
   Reportes) y toca "¿Olvidaste tu contraseña?". Ahí le aparece el mismo
   tipo de código de equipo que ya conocés de las licencias (por ejemplo
   `A1B2-C3D4-E5F6-1234`), con un botón "Copiar".
2. **Te pasa ese código.**
3. **Corrés el generador desde esta carpeta:**

   ```
   java RestablecerAcceso.java A1B2-C3D4-E5F6-1234
   ```

   Esto imprime en pantalla (no un archivo, esta vez) un código para
   copiar y pasarle de vuelta — por WhatsApp, teléfono, como sea, porque
   es corto. Requiere la misma clave privada que ya usás para las
   licencias (`clave-privada-NO-COMPARTIR.pem`, en esta misma carpeta).
4. **El cliente pega ese código** en el mismo diálogo donde tocó
   "¿Olvidaste tu contraseña?" y confirma. Si el código corresponde a su
   equipo, el programa borra la contraseña anterior y lo deja elegir una
   nueva ahí mismo.

Notá que este código NO expira ni se invalida después de usarse una vez
(no hay ningún servidor que lleve la cuenta) — sigue siendo válido para
ese mismo equipo si se lo vuelve a usar. No es un problema real para un
cliente de confianza, pero por eso mismo conviene tratarlo con el mismo
cuidado que la contraseña en sí: no lo mandes por un canal público, ni se
lo generes a alguien que no sea el dueño real de ese gimnasio.

## Reglas de cuidado con la clave privada

- **`clave-privada-NO-COMPARTIR.pem` nunca se sube a ningún lado**: ni a
  GitHub, ni a Google Drive compartido, ni se manda por WhatsApp o mail.
  Quien tenga ese archivo puede generar licencias válidas para cualquier
  computadora, así que es, en los hechos, la contraseña maestra de tu
  negocio de licencias.
- **Hacele un backup en un lugar tuyo y privado** (un pendrive que
  guardás, un gestor de contraseñas, etc.). Si lo perdés, no podés generar
  licencias nuevas — las que ya instalaste en computadoras de clientes
  van a seguir funcionando igual (la verificación es local, no depende de
  que la clave privada siga existiendo), pero para clientes nuevos vas a
  tener que generar un par de claves distinto y volver a compilar el
  programa con la clave pública nueva.
- **`clave-publica.pem`** no tiene nada de secreto — es la que ya está
  copiada adentro de `LicenciaServicio.java` (como texto en Base64) y
  viaja tranquila dentro del programa. Está acá solo de referencia, por si
  algún día necesitás volver a generarla a partir de la privada.

## Si en algún momento necesitás rotar las claves

Esto no debería hacer falta a menos que sospeches que la clave privada se
filtró. Si pasa: generá un par nuevo con OpenSSL, actualizá la constante
`CLAVE_PUBLICA_BASE64` en
`src/main/java/com/gimnasio/servicio/LicenciaServicio.java` con la clave
pública nueva, recompilá y armá un instalador nuevo. Las licencias viejas
dejan de validar (porque el programa ya no trae la clave pública vieja),
así que a los clientes existentes les tenés que generar una licencia
nueva con el par de claves nuevo y reinstalarles el programa.

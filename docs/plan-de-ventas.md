# Plan de Ventas — Sistema de Gestión de Gimnasio

## Tu punto de partida (y por qué es mejor que el de la web)

Tenés tres cosas a favor que no tuviste con el intento anterior:

1. **El dolor es real y lo viste vos mismo.** No armaste esto para "un negocio genérico" — lo armaste después de ver, entrenando ahí, cómo se maneja el cuaderno. Eso significa que cuando se lo mostrés, no estás inventando un problema para justificar una venta: estás señalando algo que él ya sufre.
2. **Ya tenés confianza construida.** Sos un cliente del lugar, no un desconocido tocando la puerta. Eso te permite mostrarlo en una charla informal, sin la presión de una "reunión de ventas" formal.
3. **Ya aprendiste de la primera vez.** Sabés que el silencio no es rechazo, y sabés que tenés que tener una respuesta lista si te preguntan el precio.

## Antes de mostrarlo: lo técnico que falta cerrar

Esto ya está anotado en el plan de diseño del proyecto, lo repito acá porque es el checklist previo a cualquier conversación de venta:

- [x] **Respaldo de datos.** ✅ Hecho. La pantalla de Reportes ahora tiene botones de "Hacer copia de seguridad" y "Restaurar copia de seguridad": copian/reemplazan el archivo único de la base (a donde el usuario elija — pendrive, carpeta de la nube, etc.), con confirmación antes de restaurar para evitar pérdidas accidentales.
- [ ] **Probarlo en una computadora realmente limpia** (sin Java, NetBeans, ni nada instalado de antes) — para confirmar que el instalador funciona solo, tal como le va a llegar al dueño real.
- [x] **Definir cómo le llegan las actualizaciones.** ✅ Hecho (30/08/2026). El instalador ahora tiene un `winUpgradeUuid` fijo (ver README → "Cómo actualizar una instalación existente"): corrés el instalador nuevo directo sobre la instalación vieja, sin desinstalar nada, y Windows lo reconoce como una actualización del mismo programa. La base de datos y la licencia no se tocan (viven aparte, en `%APPDATA%`), así que no hace falta ningún paso de backup/restore para esto.
- [ ] **Tener claro qué pasa si algo falla** — qué le vas a decir si pierde datos, si el programa no abre un día, etc. No hace falta un contrato formal para un primer cliente de confianza, pero sí tenerlo pensado antes de que te pregunten.

Ya queda solo un punto técnico (probar en una compu limpia) y uno no técnico ("letra chica" de qué pasa si algo falla) por cerrar.

## Cómo armar la primera conversación

Nada de reunión formal ni "te vengo a vender algo". Aprovechá que ya estás ahí:

- Elegí un momento tranquilo (no en medio de una clase o con gente esperando en el mostrador).
- Arrancá desde el problema, no desde el producto: "che, vi que anotan todo en el cuaderno, armé algo que capaz les sirve, ¿te lo muestro?" — dejás que el interés nazca de él, no que sea una propuesta que le cae encima.
- Mostrale el flujo real con datos de prueba: cargar un socio, registrar un pago, ver cómo se marca solo quién está por vencer. Es mucho más convincente verlo funcionar que escuchar una lista de funciones.
- Si te pregunta el precio ahí mismo, no lo esquives (ver la sección de precio abajo) — pero tampoco hace falta que sea el centro de esa primera charla. Podés cerrar con algo como "dejame afinar un par de detalles y te paso una propuesta con precio incluido esta semana", si preferís no improvisar un número en el momento.

## El tema del precio

Investigué un poco los precios de software de gestión de gimnasios a nivel internacional para tener una referencia — pero con una aclaración importante antes de los números: son productos por suscripción, en dólares, pensados para el mercado de EE.UU./Europa, y no reflejan lo que un gimnasio chico en Paraguay puede o está dispuesto a pagar. No los uses como precio de referencia directo, son solo un dato de contexto.

Lo que encontré: el software de gestión de gimnasios "genérico" internacional (Gymdesk, PushPress, Mindbody, Zen Planner, entre otros) cuesta entre **US$75 y US$300 por mes** de suscripción base, y si se suman comisiones por procesamiento de pagos y módulos extra, el costo real mensual puede llegar a varios cientos de dólares más. Todos estos son 100% por suscripción — no encontré ningún caso de pago único o licencia perpetua en ese mercado.

Esto en realidad juega a tu favor como argumento de venta: vos le vas a ofrecer algo hecho a medida, en español, en guaraníes, con soporte de alguien que conoce físicamente, por un pago único — muy por debajo de lo que cuesta ese tipo de software afuera, y sin el compromiso mensual.

No tengo datos confiables de cuánto cobra un desarrollador freelance por un proyecto a medida en Paraguay específicamente, así que no te voy a tirar un número inventado ahí. Te recomendaría armar el precio con este criterio, en vez de buscar un "precio de mercado" que no existe todavía para este tipo de sistema en tu zona:

1. **Calculá tu propio piso**: cuántas horas le metiste (diseño, código, pruebas, empaquetado) y qué valor le ponés a tu hora, aunque sea para tener una referencia interna — no necesariamente para cobrarlo así.
2. **Pensá en lo que el gimnasio se ahorra o gana** al usarlo: menos tiempo buscando quién debe, menos plata perdida por vencimientos que se pasan por alto, una imagen más profesional. Eso vale más que las horas que vos invertiste.
3. **Ajustalo a lo que ese negocio puntual puede pagar** — no es lo mismo un gimnasio de barrio chico que uno grande con varias sedes.
4. **Considerá el modelo híbrido que hablamos**: precio fijo por la licencia/instalación (lo que la mayoría de la gente en Paraguay prefiere, según lo que contaste), más un mantenimiento anual opcional y más barato para soporte y actualizaciones — así tenés algo de ingreso recurrente sin forzar una suscripción.

Sea cual sea el número, tené SIEMPRE una respuesta lista si te preguntan — aunque sea un rango — para no repetir lo que pasó con la web.

## Objeciones esperables y cómo responderlas

**"¿Y esto para qué lo necesito si ya me las arreglo con el cuaderno / una planilla?"**
No pelees contra el cuaderno o la planilla diciendo que son malos — mostrá lo puntual que hace mejor el sistema: te avisa solo quién está por vencer (no hay que revisar fecha por fecha), no se rompe si alguien borra algo sin querer, buscar a un socio es instantáneo, y si alguien te pide un comprobante se ve profesional.

**Silencio o poca reacción durante la demo.**
Ya lo hablamos — no es rechazo, es alguien pensando en su plata. No lo interpretes como que no le gustó, y no llenes el silencio de nervios ofreciendo bajar el precio sin que te lo pidan.

**"Dejame pensarlo."**
Es una respuesta normal, no necesariamente un no. Preguntale con qué se queda pensando puntualmente (¿el precio, si realmente lo va a usar el personal, si confía en que no se van a perder los datos?) para saber si hay algo concreto que resolver, en vez de asumir.

## Próximos pasos concretos

1. ~~Cerrar el punto del respaldo de datos.~~ ✅ Hecho.
2. Probar el instalador en una compu limpia.
3. Definir tu número/rango de precio con el criterio de arriba.
4. Elegir el momento para la primera charla informal con el dueño.
5. Mostrarle el sistema con datos de prueba, dejando que el interés nazca de él.

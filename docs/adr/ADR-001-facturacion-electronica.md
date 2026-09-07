# ADR-001: Facturación electrónica en el sistema de gimnasio

**Estado:** Propuesta — sin decidir todavía
**Fecha:** 31/08/2026
**Decisores:** Dan (dueño del proyecto). Falta un dato del cliente real antes de cerrar esto (ver "Ítems de acción", al final).

## Contexto

El sistema hoy registra pagos de cuota (`PagoDAO`, `SocioServicio.registrarPago()`) y genera un PDF de "Reporte mensual" con ingresos y clientes activos/inactivos (`ExportacionServicio`), pero eso es un informe interno — no es, ni pretende ser, un comprobante de venta con validez fiscal. El dueño del gimnasio necesita, aparte de eso, poder entregarle a cada socio (o a la DNIT) un documento que cuente como factura de verdad.

La pregunta que dispara este ADR: **¿el gimnasio realmente tiene que poder emitir factura?** Investigué el estado actual de la normativa paraguaya (no lo sabía de memoria, y es del tipo de cosa que cambia con resoluciones nuevas) antes de contestar.

### Marco legal en Paraguay (relevado 31/08/2026)

- Cualquier negocio formal (con RUC, facturando por una actividad económica) está obligado por la SET/DNIT a entregar un comprobante de venta por cada cobro — eso no es nuevo ni es específico de la facturación *electrónica*. La pregunta real no es "¿tiene que facturar?" (sí, si es un negocio formal), sino "¿en qué *formato* tiene que facturar hoy, y hasta cuándo le sirve ese formato?".
- Paraguay viene incorporando contribuyentes al sistema obligatorio de facturación electrónica (**SIFEN**) por tandas, desde 2022 (Resolución General 105/2021, grupos 1 a 10) hasta ahora (**Resolución General 52/2026**, grupos 19 a 24, con fechas de junio 2026 a septiembre 2027). Aparte, quienes facturan al Estado como proveedores/contratistas ya están obligados desde el 2 de enero de 2026.
- **No hay un umbral por tamaño de negocio ni por facturación anual** que determine si un gimnasio chico está adentro o afuera. La DNIT designa contribuyente por contribuyente, y avisa por un buzón electrónico llamado **Marandu**. No hay forma de saber si le toca a un negocio puntual sin que esa persona (o alguien con acceso a su cuenta) revise ese buzón.
- **Punto crítico:** una vez que a alguien le toca la obligatoriedad, el timbrado de papel deja de tener validez **al día siguiente** de esa fecha. No hay período de convivencia entre los dos sistemas — es un salto, no una transición gradual.
- Mientras no le toque, un negocio tiene dos caminos legales: seguir con **factura preimpresa/timbrado** de una imprenta autorizada, o usar **e-Kuatia'i** — el portal *gratuito* que da la DNIT para que negocios chicos carguen facturas electrónicas a mano, una por una, sin necesitar ningún software propio. La adhesión a SIFEN también se puede hacer *voluntariamente* antes de que toque, si el negocio ya usa algún sistema propio.
- Para quien sí necesita integrar la facturación electrónica **desde su propio software** (en vez de cargar a mano en e-Kuatia'i), la DNIT distingue justamente eso como **e-Kuatia** (sin el "i" final) — un desarrollo propio o de un tercero, alineado a las especificaciones técnicas oficiales de SIFEN: el documento se arma en XML, se firma digitalmente con un certificado del contribuyente, y se manda al webservice de SIFEN, que devuelve un código de control (CDC) y habilita generar la representación gráfica (el equivalente al PDF de la factura).
- Existen empresas paraguayas que ofrecen esa parte (armar el XML, firmar, hablar con SIFEN) como un servicio con API, para que un sistema de terceros —como este— no tenga que implementar el protocolo de SIFEN directamente. Por ejemplo, **Sifende** expone una API REST en JSON (vos le mandás los datos de la factura en JSON, ellos arman y firman el XML, guardan el certificado digital del cliente cifrado de su lado) con un plan gratuito de 100 documentos/mes y planes pagos desde ~99.000 Gs./mes para 500 documentos.

### Lo que esto significa para el gimnasio de Dan

No hay una respuesta única de "sí, tiene que facturar" o "no, todavía no" sin este dato puntual: **si el gimnasio ya está registrado como contribuyente formal (tiene RUC) y, de ser así, si la DNIT ya lo notificó por Marandu con una fecha de obligatoriedad SIFEN.** Ese dato no es técnico, es del negocio del cliente — ver "Ítems de acción" al final.

Lo que sí es cierto para cualquiera de los dos escenarios: la tendencia es que **tarde o temprano todos terminan obligados** (la DNIT no dejó de sumar tandas desde 2022), así que diseñar esto ahora — aunque el cliente actual todavía use timbrado — evita rehacer el trabajo el día que le toque.

## Decisión

*(Sin definir — este documento presenta las opciones para que Dan decida antes de tocar código.)*

## Opciones consideradas

### Opción A: El sistema no factura — el dueño sigue emitiendo aparte

El sistema queda como está: registra el pago y, como mucho, imprime un recibo interno no fiscal (sin validez ante la SET). El dueño del gimnasio sigue usando e-Kuatia'i o timbrado por su cuenta, cargando cada cobro a mano en un sistema aparte del de Dan.

| Dimensión | Evaluación |
|---|---|
| Complejidad | Baja — no hay nada nuevo que construir |
| Costo | Ninguno para Dan ni para el cliente |
| Mantenimiento | Ninguno — no depende de que SIFEN cambie reglas |
| Valor para vender el producto | Bajo — el "no puedo facturar con esto" que motivó este ADR sigue sin resolverse |

**Pros:**
- Cero riesgo técnico, cero mantenimiento futuro.
- No hay nada que certificar ni que mantener sincronizado con cambios de la DNIT.

**Contras:**
- El dueño carga cada cobro dos veces (una en el sistema de Dan, otra en e-Kuatia'i) — doble trabajo, doble chance de que los números no coincidan entre "lo que dice el sistema" y "lo que se facturó de verdad".
- No es un diferencial de venta — cualquier competidor con una planilla de Excel "resuelve" lo mismo.

### Opción B: Integrar un proveedor externo de facturación electrónica (vía API)

El sistema le pega a la API de un proveedor tipo Sifende cada vez que se registra un pago (o bajo demanda, con un botón "Facturar" en Registrar pago): le manda los datos del socio y el monto en JSON, el proveedor arma y firma el XML, lo manda a SIFEN, y devuelve el CDC + el PDF/KuDE ya armado, que el sistema puede guardar o mostrar.

| Dimensión | Evaluación |
|---|---|
| Complejidad | Media — un cliente HTTP + JSON (con `java.net.http.HttpClient`, ya incluido en el JDK, sin dependencia nueva) hablando con una API bien documentada, no con el protocolo crudo de SIFEN |
| Costo | El plan gratuito de Sifende (100 doc/mes) probablemente alcanza para un gimnasio chico; si crece, ~99.000 Gs./mes por 500 — costo que se le traslada al cliente como parte del valor del sistema |
| Mantenimiento | Bajo — si SIFEN cambia el protocolo, es problema del proveedor, no de Dan |
| Valor para vender el producto | Alto — "el sistema factura solo" es un diferencial real |

**Pros:**
- No hay que tocar SOAP, XML, ni certificados digitales a mano — el trabajo de Dan se reduce a un cliente REST/JSON, algo ya dentro de lo que maneja el proyecto (similar en espíritu a cómo ya usa Apache POI/PDFBox como piezas externas).
- El certificado digital del cliente lo guarda y usa el proveedor, no el sistema de Dan — menos superficie de la que hacerse responsable en cuanto a seguridad.
- Escala con el negocio: un plan gratuito para arrancar, y planes pagos si el gimnasio (o Dan, vendiéndolo a más gimnasios) crece.

**Contras:**
- Depende de un tercero: si Sifende (o el que se elija) cambia precios, tiene una caída, o cierra, el sistema de Dan queda con esa dependencia.
- El cliente necesita igual sacar su propio certificado digital (para dárselo al proveedor) y estar de acuerdo con pagar la suscripción una vez que supere el plan gratuito.
- Impone una app en producción con conexión a internet — cosa que hoy el sistema no necesita para nada (SQLite local, sin red).

### Opción C: Integración directa con SIFEN (sin intermediarios)

El propio sistema de Dan arma el XML, lo firma con el certificado digital del contribuyente, y habla directo con el webservice de SIFEN (ambiente de prueba primero, después producción).

| Dimensión | Evaluación |
|---|---|
| Complejidad | Alta — protocolo SOAP/XML propio de SIFEN, manejo de certificados digitales, modo de contingencia si SIFEN está caído, y superar el proceso de homologación de la DNIT antes de poder facturar en serio |
| Costo | Sin costo recurrente de terceros, pero sí el tiempo de desarrollo (bastante) y el certificado digital del cliente igual hace falta |
| Mantenimiento | Alto — cualquier cambio de la DNIT en el esquema XML o el webservice es responsabilidad exclusiva de Dan mantenerlo al día |
| Valor para vender el producto | Alto, pero con más riesgo de que salga mal en el peor momento (justo cuando el cliente necesita facturar) |

**Pros:**
- Sin dependencia de un tercero ni costo recurrente por documento.
- Control total del proceso.

**Contras:**
- Es, en los hechos, un subsistema entero aparte del resto del programa — para un desarrollador part-time con un solo cliente hoy, es una cantidad de trabajo y de riesgo de mantenimiento difícil de justificar todavía.
- Un error de implementación acá no es un bug de UI molesto — es un problema fiscal real para el cliente.

## Análisis de la disyuntiva

La decisión real no es "¿cuál es la mejor arquitectura en abstracto?" sino "¿cuánto tiempo y riesgo fiscal está dispuesto a asumir Dan, para un producto que hoy tiene un solo cliente real?". La Opción C recién se justifica si este sistema termina vendiéndose a muchos gimnasios y factura un volumen alto de documentos por mes (ahí el costo por documento de un proveedor externo empieza a pesar). La Opción A es la más rápida pero no resuelve el problema de fondo que motivó esta conversación. La Opción B es, en esencia, tercerizar exactamente la parte que más riesgo/mantenimiento tiene (el protocolo fiscal en sí) y quedarse con la parte que sí le agrega valor al cliente del gimnasio (que el pago y la factura salgan del mismo lugar, sin cargar todo dos veces).

## Consecuencias

- **Si se elige la Opción A:** no cambia nada en el corto plazo, pero el problema original ("no puedo vender esto sin factura") sigue abierto.
- **Si se elige la Opción B:** el sistema pasa de ser 100% local/sin red (SQLite nomás) a depender de una conexión a internet al menos para el momento de facturar — hay que decidir qué pasa si no hay conexión (¿el pago se registra igual y la factura queda pendiente para reintentar?). También hace falta que el cliente saque su propio certificado digital, lo cual es un trámite del cliente, no de Dan.
- **En cualquiera de las dos (B o C):** hace falta guardar en la base el CDC y/o el PDF de cada factura emitida, para poder reimprimirla o consultarla después — probablemente una tabla nueva (`facturas`) relacionada con `pagos`.
- **Revisar más adelante:** si el sistema empieza a venderse a varios gimnasios, conviene revisar si el costo por documento de un proveedor tipo Sifende sigue siendo conveniente o si ya se justifica evaluar la Opción C.

## Ítems de acción

1. [ ] **Antes de decidir la arquitectura:** confirmar con el cliente real si el gimnasio tiene RUC y está registrado como contribuyente formal, y si ya recibió alguna notificación de obligatoriedad SIFEN en su buzón Marandu (o si sigue con timbrado/e-Kuatia'i sin apuro).
2. [ ] Decidir entre Opción A, B o C (o una combinación: por ejemplo, empezar con A y dejar B como mejora futura documentada en `mejoras-futuras.md`).
3. [ ] Si se elige B: cotizar/comparar Sifende contra al menos otro proveedor paraguayo antes de comprometerse, y confirmar qué pasa con el plan gratuito si el gimnasio crece.
4. [ ] Si se elige B o C: diseñar la tabla `facturas` y el flujo de "qué pasa si falla la conexión a internet en el momento de facturar" (dado que hoy el programa nunca necesitó red para nada).
5. [ ] Actualizar `docs/plan-diseno-sistema.md` y `plan-de-ventas.md` con lo que se decida acá, una vez cerrado.

## Adenda (07/09/2026): costo y la restricción de que el programa es local

Después de escribir este documento, surgieron dos preguntas más antes de decidir: si facturar implica un costo adicional, y que el sistema fue pensado explícitamente como una herramienta local, sin acceso a internet, cuyo objetivo es ordenar y observar clientes — no una plataforma conectada. Esto no cambia el análisis de arriba, pero lo completa.

### ¿Hay costo adicional?

- **Opción A (no facturar desde el sistema):** cero costo, ni para Dan ni para el cliente. El dueño sigue con e-Kuatia'i o timbrado por su cuenta, como ya lo hace hoy.
- **Opción B (proveedor externo tipo Sifende):** el costo tiene dos partes. Primero, el costo recurrente del proveedor — probablemente cero mientras el gimnasio esté dentro del plan gratuito (100 documentos/mes; un gimnasio chico o mediano con un cobro por socio por mes rara vez lo supera), y ~99.000 Gs./mes si lo supera. Segundo, el tiempo de desarrollo de Dan para integrar la API — un costo único, de tiempo, no de dinero en efectivo, salvo que Dan decida cobrarlo aparte como desarrollo adicional. Quién paga qué es una decisión de negocio, no técnica: lo razonable es que el costo recurrente del proveedor (si el gimnasio lo supera) se lo traslade el dueño del gimnasio, ya sea como parte de una cuota de mantenimiento mensual del sistema o como línea aparte — no es algo que Dan deba absorber indefinidamente.
- **Opción C (integración directa con SIFEN):** sin costo recurrente de terceros, pero con el mayor costo en tiempo de desarrollo de las tres opciones, y con mantenimiento continuo a cargo de Dan cada vez que la DNIT cambie algo del protocolo.

En criollo: la única opción sin costo es la A. Cualquier otra implica, tarde o temprano, algún costo recurrente que hay que decidir quién paga.

### La restricción de que el programa es local

Este es el punto que más pesa. Hoy el sistema no necesita internet para nada — todo vive en un archivo SQLite en la máquina del cliente. Emitir factura electrónica (Opciones B o C) rompe eso, aunque no de la misma forma en los dos casos:

- No hace falta que el programa entero pase a depender de internet todo el tiempo. El patrón normal en este tipo de sistemas (como cualquier punto de venta con facturación electrónica) es: el programa sigue local igual que ahora, y sólo el momento puntual de "Emitir factura" necesita conexión — si no hay internet en ese momento, el pago se registra igual (como ya hace hoy) y la factura queda pendiente para reintentar cuando vuelva la conexión. Registrar socios, cobros y reportes no cambian en nada.
- Pero eso sigue asumiendo que la computadora del gimnasio puede conectarse a internet en algún momento (aunque sea un rato, con el wifi del local o el celular del dueño). Si el lugar literalmente no tiene forma de conectarse nunca, ni siquiera puntualmente, entonces las Opciones B y C quedan descartadas de raíz — no por costo ni por complejidad, sino porque técnicamente no se puede hablar con un servidor externo sin red. En ese escenario, la Opción A no es "la más conservadora": es la única que puede funcionar.

Este es el dato que falta y que cambia la recomendación: si la computadora donde corre el sistema tiene alguna forma de conexión a internet (wifi del local, datos móviles, lo que sea), aunque el programa hoy no la use, o si el lugar directamente no tiene internet en absoluto.

**Resuelto (07/09/2026):** confirmado que la computadora del gimnasio sí puede conectarse a internet de alguna forma. Esto deja la Opción B técnicamente viable como función bajo demanda (solo se conecta al momento de facturar) — no descarta nada por sí sola. Sigue pendiente el ítem de acción #1 (confirmar RUC/Marandu con el cliente real) antes de elegir entre A y B.

### Opciones para hablar con el dueño

1. **No facturar desde el sistema (Opción A).** Costo cero. El dueño sigue emitiendo por separado (e-Kuatia'i/timbrado). La opción más simple, y la que corresponde si el lugar no tiene internet.
2. **Facturar bajo demanda vía un proveedor externo (Opción B)**, como una función que se conecta a internet nada más en el momento de facturar. Tiene costo (gratis al principio, ~99.000 Gs./mes si el volumen crece) y requiere que el cliente pueda conectarse a internet aunque sea esporádicamente. Es la que mejor vende el producto sin meterse en el protocolo de SIFEN directamente.
3. **Integración directa con SIFEN (Opción C).** Sin costo recurrente de terceros, pero con mucho más tiempo de desarrollo y mantenimiento a cargo de Dan. No se recomienda para un solo cliente hoy — tiene sentido sólo si el sistema se vende a muchos gimnasios y el volumen de facturas justifica no depender de un proveedor externo.

**Recomendación con lo que se sabe hoy:** arrancar con la Opción A (no romper el diseño local del sistema, cero costo, cero riesgo) y dejar la Opción B documentada en `mejoras-futuras.md` como upgrade pago, para ofrecerla el día que el cliente realmente lo necesite (le llegue la notificación de SIFEN por Marandu, o decida que quiere facturar desde el mismo sistema). Esto evita construir una dependencia de internet antes de saber si el cliente puede o quiere asumirla.


## Fuentes consultadas (31/08/2026)

- [Facturación Electrónica en Paraguay 2026: Nuevos Obligados, Calendario de la DNIT — Avanzia Legal](https://www.avanzialegal.com/blog/factura-electronica-sifen-2026-nuevos-obligados-calendario-dnit)
- [Cronograma de obligatoriedad de facturación electrónica — GOEKUA](https://goekua.com.py/blog/cronograma-obligatoriedad-facturacion-electronica.html)
- [Paraguay 2026: SIFEN y la nueva etapa operativa de la facturación electrónica — LLB Solutions](https://llbsolutions.com/es/paraguay-2026-sifen-y-la-nueva-etapa-operativa-de-la-facturacion-electronica/)
- [Sifende — Facturación Electrónica simple y rápida para Paraguay](https://www.sifende.com.py/)

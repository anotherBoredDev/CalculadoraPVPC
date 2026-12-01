# Plan de desarrollo: calculadora de coste de energía PVPC

## 1. Objetivo

Desarrollar una aplicación Java de consola que calcule el coste de la **energía consumida** durante un mes seleccionado, aplicando a cada consumo horario el precio PVPC correspondiente obtenido de ESIOS.

El usuario proporcionará:

- El mes y año que quiere consultar.
- La ruta al fichero CSV con el consumo de cada hora del mes, expresado en kWh.
- La potencia contratada en P1 (punta) y P2 (valle), en kW, como datos de entrada solicitados.

La aplicación leerá el CSV, descargará los precios horarios PVPC de ESIOS, asociará cada consumo con el precio de su intervalo y mostrará el coste de energía resultante. También ofrecerá un modo separado para consultar el último precio horario PVPC publicado para la hora actual.

## 2. Alcance

### Incluido

- Aplicación de consola Java 21 y Maven, siguiendo la estructura existente del proyecto.
- Entrada por consola del mes, año, ruta al CSV y potencias contratadas P1/P2.
- Lectura y validación de los consumos horarios del CSV.
- Consulta de precios históricos PVPC de ESIOS para el periodo seleccionado.
- Consulta opcional del último precio horario PVPC publicado para la hora actual (`--actual`), excluyendo precios futuros.
- Cálculo del coste de energía mediante consumo horario por precio horario.
- Presentación del consumo total y del coste de energía calculado.
- Protección del token de ESIOS: no debe guardarse en el código ni imprimirse en consola.

### Excluido

La aplicación **no calculará una factura completa**. En concreto, no calculará:

- El término de potencia asociado a P1/P2.
- Impuestos.
- Alquiler del contador.
- Peajes, cargos ni otros conceptos.

Las potencias P1/P2 se pedirán y validarán como datos de entrada, pero no se utilizarán en el cálculo del coste de energía. El resultado se identificará como coste de energía PVPC, no como total de factura.

## 3. Supuestos y reglas generales

- La tarifa de referencia para interpretar los datos P1/P2 será 2.0TD, aunque esos valores no intervengan en el cálculo de energía.
- El precio PVPC es horario. Para cada intervalo se calculará:

  `coste_horario = consumo_kWh × precio_PVPC_en_euros_por_kWh`

  `coste_energia_mes = suma(coste_horario de todos los intervalos)`

- Los precios horarios y los consumos se alinearán usando la hora oficial de España peninsular (`Europe/Madrid`), teniendo en cuenta los cambios de hora.
- Se comprobarán en la documentación y respuestas reales de ESIOS el indicador PVPC adecuado, las unidades, la zona temporal, la granularidad y la forma de representar cada intervalo. No se fijarán identificadores o unidades sin verificarlos.
- El mes y año indicados determinan el periodo que se consulta en ESIOS y contra el que se validan las filas del CSV.
- Si se consulta un mes en curso, la aplicación advertirá que los datos disponibles pueden ser parciales.
- Si surgen dudas de alcance o de qué debe calcularse durante el desarrollo, se consultará al usuario antes de tomar una decisión que cambie el resultado.

## 4. Fases de trabajo

### Fase 1: Revisar el proyecto y definir entradas y salida

1. Revisar la estructura actual de Maven y Java 21.
2. Definir los datos que se pedirán por consola:
   - Año y mes.
   - Ruta al fichero CSV.
   - Potencia P1 en kW.
   - Potencia P2 en kW.
3. Definir y documentar el formato CSV: nombres de columnas, formato de fecha/hora, separador, representación decimal y unidades. El fichero contendrá un registro por intervalo horario con fecha/hora y consumo en kWh.
4. Definir la salida: consumo total del periodo y coste total de energía PVPC. No se mostrará un total de factura.

**Resultado:** contrato de entrada y salida documentado, incluido un ejemplo ficticio de CSV.

### Fase 2: Diseñar la estructura de la aplicación

Separar responsabilidades para no mezclar lectura de consola, fichero, API y cálculo. Definir componentes sencillos equivalentes a:

- Modelo de intervalo de consumo.
- Modelo de precio horario PVPC.
- Cliente HTTP de ESIOS.
- Lector y validador de CSV.
- Servicio de cálculo del coste de energía.
- Presentación por consola y coordinación desde `Main`.

La estructura debe ser proporcionada al tamaño del programa y mantener la fórmula de cálculo independiente de la consola y de la API.

**Resultado:** responsabilidades separadas y lógica de cálculo comprobable por sí sola.

### Fase 3: Implementar la lectura y validación del CSV

1. Pedir al usuario la ruta del fichero y abrirlo de forma segura.
2. Validar que el fichero exista, pueda leerse y tenga las columnas y formato documentados.
3. Validar que cada consumo sea numérico y no negativo.
4. Comprobar que todas las filas pertenezcan al mes y año seleccionados.
5. Detectar filas duplicadas, intervalos ausentes, fechas inválidas y valores mal formados.
6. Revisar los días de cambio de hora: puede haber una hora repetida en otoño o una hora inexistente en primavera. El formato elegido debe permitir distinguir correctamente los intervalos repetidos mediante zona horaria, offset u otro identificador inequívoco.
7. Mostrar errores con el número de fila y una explicación útil, sin iniciar un cálculo con datos ambiguos o inválidos.
8. Validar que P1/P2 sean números no negativos. Se conservarán como datos de entrada, pero no se aplicarán al coste de energía.

**Resultado:** datos horarios inequívocos, completos según las reglas acordadas y validados antes del cálculo.

### Fase 4: Integrar la API de ESIOS de forma segura

1. Confirmar la documentación vigente de ESIOS, el endpoint, el indicador del PVPC y el formato de consulta por intervalo de fechas.
2. Implementar la petición HTTP para descargar los precios horarios del mes seleccionado y otra consulta para obtener los precios recientes.
3. Para el modo de precio actual, seleccionar el intervalo más reciente con hora de inicio menor o igual al momento de la consulta; no mostrar como actual un precio futuro publicado por adelantado.
4. Leer el token desde una variable de entorno, por ejemplo `ESIOS_TOKEN`.
5. No incluir el token en el código, repositorio, archivos de ejemplo, mensajes de error ni logs.
6. Gestionar errores HTTP, problemas de conexión, respuestas vacías o mal formadas y limitaciones de consulta.
7. Normalizar los precios a un modelo interno, conservando el intervalo temporal y la unidad original.
8. Verificar las unidades del indicador y convertir a euros por kWh cuando sea necesario; documentar la conversión.

**Resultado:** consulta del PVPC del periodo seleccionado con errores comprensibles y credenciales protegidas.

### Fase 5: Emparejar los datos y calcular el coste de energía

Para cada intervalo horario `h`:

`coste_h = consumo_kWh_h × precio_PVPC_euros_por_kWh_h`

Al finalizar:

`coste_energia_mes = suma(coste_h)`

1. Asociar cada consumo con el precio ESIOS que cubra exactamente el mismo intervalo.
2. Usar fecha, hora y zona horaria para emparejar; no asociar datos solo por el número de hora.
3. Señalar o rechazar intervalos que no tengan precio, sin inventar ni sustituir valores.
4. Mantener precisión suficiente durante los cálculos y redondear únicamente al presentar el resultado, según las reglas que se definan.
5. No sumar costes de potencia ni otros conceptos excluidos del alcance.

**Resultado:** coste de energía del periodo calculado a partir del consumo horario y del PVPC horario correspondiente.

### Fase 6: Presentar el resultado por consola

En modo de cálculo mensual, el resumen incluirá:

- Mes y año consultados.
- Ruta del CSV (sin exponer información sensible innecesaria).
- Número de intervalos de consumo válidos.
- Consumo total en kWh.
- Potencia P1 y P2 introducidas, identificadas como datos informativos que no intervienen en el cálculo.
- Coste total de energía PVPC.
- Avisos cuando haya datos parciales o limitaciones de ESIOS.

El resultado se etiquetará como **coste de energía PVPC** y no como factura total. En modo `--actual`, se mostrará el último intervalo horario ya iniciado y disponible en ESIOS, su fecha/hora local y el precio en €/kWh, dejando claro que no es una cotización en tiempo real por segundo. Los errores deberán explicar cómo corregir el problema, indicando el intervalo o fila afectada cuando proceda.

### Fase 7: Pruebas

Añadir pruebas automatizadas para:

- Cálculo de `kWh × precio` y suma de varios intervalos.
- Conversión de unidades, si ESIOS no devuelve euros por kWh.
- Lectura del CSV válido y rechazo de formatos o filas inválidas.
- Validación de mes, año, fechas, consumos y potencias.
- Detección de filas duplicadas y de intervalos sin consumo.
- Asociación exacta de cada consumo con el intervalo PVPC correspondiente.
- Selección del último precio ya iniciado, ignorando intervalos futuros que ESIOS pueda publicar por adelantado.
- Cambios de hora de primavera y otoño en `Europe/Madrid`.
- Respuestas vacías, errores y datos incompletos de ESIOS.
- Garantía de que el token no aparece en logs o mensajes de error.
- Confirmación de que P1/P2 no afectan al resultado del coste de energía.

Las pruebas del cálculo y del CSV utilizarán datos preparados y no dependerán de una conexión real a ESIOS. La integración con ESIOS se comprobará aparte mediante una prueba controlada.

### Fase 8: Documentar y ejecutar

1. Documentar cómo configurar `ESIOS_TOKEN` en el sistema del usuario.
2. Documentar la ruta y el formato del CSV, incluyendo un ejemplo ficticio.
3. Explicar cómo compilar y ejecutar el programa con Maven.
4. Explicar que el resultado cubre solo la energía valorada con PVPC y excluye potencia, impuestos, alquiler del contador y otros conceptos de factura.
5. Añadir instrucciones para resolver errores de token, conexión, formato CSV y datos horarios incompletos.

## 5. Criterios de aceptación

La primera versión se considerará lista cuando:

- El usuario pueda indicar mes, año, ruta del CSV y potencias P1/P2.
- El CSV se lea y valide con mensajes de error útiles.
- Se obtengan de ESIOS los precios horarios correspondientes al periodo, sin exponer el token.
- Se pueda consultar el último precio horario disponible para la hora actual, diferenciándolo de precios futuros publicados por adelantado.
- Cada consumo se empareje con el precio del intervalo y zona horaria correctos.
- El coste resultante sea la suma del consumo horario multiplicado por el PVPC horario correspondiente.
- P1/P2 se acepten como datos informativos, pero no alteren el coste calculado.
- Se detecten y expliquen intervalos ausentes, duplicados o ambiguos.
- La salida indique claramente que se calcula solo el coste de energía, no el total de una factura.
- Las fórmulas, el CSV y los casos de cambio horario estén cubiertos por pruebas.
- El proyecto compile y pueda ejecutarse siguiendo las instrucciones documentadas.

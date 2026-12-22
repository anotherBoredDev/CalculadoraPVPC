# Estimador de factura eléctrica PVPC

Aplicación Java 21 (GUI JavaFX + consola) para estimar una factura residencial **PVPC 2.0TD de la Península** a partir del consumo horario de un CSV y precios PVPC de ESIOS. Calcula energía, potencia P1/P2, alquiler de contador (si se indica), impuesto eléctrico e IVA, y muestra el desglose.

Es una estimación de los conceptos recurrentes acordados; excluye descuentos/beneficios y financiación del bono social, autoconsumo/excedentes, servicios adicionales y ajustes no recurrentes. La potencia se considera constante durante el periodo.

## Requisitos y compilación

- Java 21.
- Maven 3.9 o posterior.
- Token ESIOS para consultar precios reales.

Desde la raíz del proyecto:

```powershell
mvn test
mvn package
```

El JAR ejecutable (Windows) se genera en `target/CalculadoraPvpc-1.0-SNAPSHOT.jar`.

## Ejecución

### Interfaz gráfica (por defecto)

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar
```

También en desarrollo:

```powershell
mvn javafx:run
```

La GUI permite:

- Consultar el **último precio PVPC publicado** (ESIOS, Península), sin CSV.
- Seleccionar el CSV de consumo, rellenar P1/P2 (kW), indicar si el contador está alquilado y su importe diario antes de impuestos, y la fecha de emisión (`AAAA-MM-DD`).
- Elegir modo de precios **Real (ESIOS)** o **Demo (ficticio)** y calcular la estimación.
- Ver un gráfico del precio PVPC horario del periodo, el desglose de la factura y la ruta del CSV de detalle generado (con botón para abrir la carpeta).

### Consola (compatibilidad)

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --consola
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --consola --demo
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --consola --actual
```

Por compatibilidad, `--demo` y `--actual` sin `--consola` también funcionan en modo consola.

## Token de ESIOS

Copia `.env.example` como `.env` en la raíz del proyecto y sustituye el valor de `ESIOS_TOKEN`:

```text
ESIOS_TOKEN=pega_aqui_tu_token
```

La aplicación busca primero la variable de entorno `ESIOS_TOKEN` y después `.env` en el directorio desde el que se ejecuta. `.env` está excluido de Git; no compartas ni publiques el token. La GUI no pide ni guarda el token: usa esta misma configuración.

En PowerShell también puede configurarse para la sesión actual:

```powershell
$env:ESIOS_TOKEN = "pega_aqui_tu_token"
```

## Formato del CSV de consumo

El CSV define por sí mismo el periodo facturado: no se pide mes ni fechas de inicio/fin. La primera fila comienza el periodo y el intervalo termina una hora después del timestamp de la última fila.

Cada timestamp debe ser el **inicio** de una hora, incluir el offset de Península (`+01:00` o `+02:00`) y estar ordenado en secuencia continua. Así se puede distinguir la hora repetida durante el cambio horario:

```csv
datetime,consumption_kwh
2026-10-25T00:00:00+02:00,0.35
2026-10-25T01:00:00+02:00,0.42
2026-10-25T02:00:00+02:00,0.18
2026-10-25T02:00:00+01:00,0.21
2026-10-25T03:00:00+01:00,0.19
```

Se aceptan también los encabezados `fecha_hora,consumo_kwh` y CSV separado por punto y coma con coma decimal, por ejemplo `2026-10-25T00:00:00+02:00;0,35`. Los consumos son kWh por intervalo horario, deben ser no negativos y el fichero debe contener todos los intervalos consecutivos. Un CSV desordenado, incompleto, con offset incorrecto o con datos inválidos se rechaza con un error.

## Resultado

El resultado desglosa energía, potencia P1/P2, alquiler, impuesto eléctrico, IVA y total. Junto al fichero de entrada se crea un CSV `*-detalle.csv` con fecha/hora, consumo, precio PVPC y coste horario. Si ese nombre ya existe, el programa conserva el fichero y elige otro sufijo.

## Tarifas y fuentes

- El término horario de energía se consulta en ESIOS, indicador 1001, geo Península 8741. ESIOS lo publica en €/MWh; se convierte a €/kWh dividiendo por 1000.
- Las tarifas oficiales del término de potencia están versionadas en `src/main/resources/power-rates.csv` y tienen vigencia para 2025 y 2026. Incluyen peajes, cargos y el margen fijo PVPC de P1. Para fechas fuera de esos periodos el programa falla explícitamente; no extrapola tarifas.
- Los tipos del impuesto eléctrico e IVA están versionados por fecha de emisión en `src/main/resources/tax-rates.csv` (2025 y 2026). Los valores fiscales pueden cambiar por normativa y deben actualizarse con las fuentes oficiales.
- Referencias principales: [ESIOS](https://api.esios.ree.es/indicators/1001), [Resolución CNMC 2025 (BOE-A-2024-26218)](https://www.boe.es/buscar/doc.php?id=BOE-A-2024-26218), [Orden TED/1487/2024 (cargos 2025)](https://www.boe.es/buscar/doc.php?id=BOE-A-2024-27289), [Resolución CNMC 2026 (BOE-A-2025-26348)](https://www.boe.es/buscar/doc.php?id=BOE-A-2025-26348), [Orden TED/1524/2025 (cargos 2026)](https://www.boe.es/buscar/doc.php?id=BOE-A-2025-26705), [AEAT—Impuesto eléctrico](https://sede.agenciatributaria.gob.es/Sede/impuestos-especiales-medioambientales/impuesto-especial-sobre-electricidad.html), [Ley 38/1992](https://www.boe.es/buscar/act.php?id=BOE-A-1992-28741) y [Ley 37/1992](https://www.boe.es/buscar/act.php?id=BOE-A-1992-28740).

El impuesto eléctrico se calcula sobre energía y potencia (con su mínimo legal por MWh); no incluye el alquiler del contador. El IVA se aplica también al impuesto eléctrico y al alquiler. Se redondean los conceptos monetarios a céntimos.

## Modos adicionales

Consulta el último precio horario PVPC publicado para la hora actual (necesita token):

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --consola --actual
```

Es un precio horario ya publicado, no una cotización en tiempo real por segundo.

Prueba el flujo completo sin token ni conexión a ESIOS:

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --consola --demo
```

El modo demo usa precios horarios inventados, pero conserva las tarifas de potencia e impuestos versionados. El programa lo advierte; el importe demo **no es una factura ni un precio PVPC real**.

# Calculadora de coste de energía PVPC

Aplicación Java de consola que multiplica el consumo de cada hora por el precio PVPC horario de ESIOS y suma el coste de energía de un mes. **No calcula una factura completa**: excluye término de potencia, impuestos, alquiler del contador y otros conceptos.

## Requisitos

- Java 21.
- Maven 3.9 o posterior.
- Token de acceso a la API de ESIOS para el modo real.

## Configurar el token

En la raíz del proyecto hay un fichero `.env.example`. Cópialo como `.env` y sustituye el valor de `ESIOS_TOKEN`:

```text
ESIOS_TOKEN=pega_aqui_tu_token
```

La aplicación busca primero la variable de entorno `ESIOS_TOKEN` y después el fichero `.env` del directorio desde el que se ejecuta. `.env` está excluido de Git; no compartas ni publiques el token.

En PowerShell también puede configurarse para la sesión actual:

```powershell
$env:ESIOS_TOKEN = "pega_aqui_tu_token"
```

## Formato del CSV

El fichero debe tener un registro por cada hora del mes. El timestamp debe incluir el offset de zona horaria para distinguir las horas repetidas durante el cambio horario:

```csv
datetime,consumption_kwh
2026-10-02T00:00:00+02:00,0.35
2026-10-02T01:00:00+02:00,0.42
2026-10-02T02:00:00+02:00,0.18
```

También se aceptan los encabezados `fecha_hora,consumo_kwh` y CSV separado por punto y coma con coma decimal, por ejemplo `2026-10-02T00:00:00+02:00;0,35`. Los valores de consumo deben ser no negativos y estar expresados en kWh por intervalo horario. Se validará que estén presentes todos los intervalos del mes elegido.

## Ejecutar

Desde la raíz del proyecto:

```powershell
mvn test
mvn package
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar
```

La aplicación pedirá el mes (`AAAA-MM`), la ruta al CSV y las potencias contratadas P1/P2. Estas dos últimas se muestran como datos informativos y **no intervienen** en el coste de energía calculado.

Para consultar el último precio horario PVPC publicado para la hora actual, ejecuta:

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --actual
```

El precio PVPC es horario: se muestra el último intervalo publicado disponible, no una cotización en tiempo real por segundo.

El programa consulta el indicador ESIOS 1001, filtrado para la península (geo_id 8741). ESIOS publica ese precio en €/MWh; la aplicación convierte el valor a €/kWh dividiéndolo por 1000 antes de multiplicarlo por el consumo.

## Modo de demostración

Para probar el flujo sin un token ni conexión a ESIOS:

```powershell
java -jar target/CalculadoraPvpc-1.0-SNAPSHOT.jar --demo
```

El modo demo usa precios inventados según la hora del día. El resultado se marca en pantalla y **no debe interpretarse como PVPC real**.

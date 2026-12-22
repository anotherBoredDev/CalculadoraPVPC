# Estimador de factura PVPC 2.0TD (Península)

Glosario del dominio de estimación de facturas residenciales acogidas al PVPC 2.0TD en la Península.

## Tarifa y precios

**PVPC 2.0TD Península**:
Tarifa regulada de electricidad para suministros residenciales en la Península, con precios horarios de energía y dos periodos de potencia.
_Avoid_: tarifa regulada, tarifa doméstica

**Precio PVPC**:
Precio horario de la energía en €/kWh publicado para el ámbito peninsular; en el modo ficticio se sustituye por un valor inventado para pruebas.
_Avoid_: precio de mercado, cotización en tiempo real

**Último precio publicado**:
El **Precio PVPC** de la hora más reciente ya publicada, no un valor en tiempo real.
_Avoid_: precio actual, precio en directo

**Modo de precios**:
Elección entre **Precios PVPC** publicados y precios ficticios de prueba para estimar un **Periodo facturado**.
_Avoid_: demoMode, bandera demo

## Periodo y consumo

**Periodo facturado**:
Intervalo continuo de **Intervalos horarios** que se estima, determinado por el primer y el último consumo registrado, con **Fin exclusivo**.
_Avoid_: mes facturado, ciclo de facturación

**Fin exclusivo**:
Límite superior no incluido del **Periodo facturado**, igual al inicio del último **Intervalo horario** más una hora.
_Avoid_: fecha de fin, hora final consumida

**Intervalo horario**:
Unidad de una hora de consumo y de **Precio PVPC** dentro del **Periodo facturado**.
_Avoid_: hora, fila de consumo

**Potencia contratada P1 / P2**:
Potencia contratada en kW correspondiente a los periodos tarifarios P1 y P2, considerada constante durante todo el **Periodo facturado**.
_Avoid_: potencia punta y valle, potencia máxima

## Importes e impuestos

**Alquiler del contador**:
Importe diario antes de impuestos por el equipo de medida cuando está alquilado; entra en la base del **IVA** pero no en la del **IEE**.
_Avoid_: alquiler del equipo de medida, cargo de contador

**IEE (Impuesto Especial sobre la Electricidad)**:
Impuesto que grava la energía y la potencia del **Periodo facturado**, con mínimo legal por MWh y sin incluir el **Alquiler del contador**.
_Avoid_: impuesto eléctrico, electricityTax

**IVA**:
Impuesto aplicado al conjunto de conceptos recurrentes de la estimación, incluidos el **IEE** y el **Alquiler del contador**.
_Avoid_: impuesto sobre el consumo

**Desglose**:
Relación de importes estimados —energía, potencia P1/P2, **Alquiler del contador**, **IEE**, **IVA** y total— correspondiente al **Periodo facturado** y la **Fecha de emisión**.
_Avoid_: factura, total estimado

## Fechas y tarifas versionadas

**Fecha de emisión**:
Fecha de emisión de la factura, introducida por separado, que determina los tipos de potencia y fiscales aplicables; distinta del **Periodo facturado**.
_Avoid_: invoiceDate, fecha de factura, fecha de consumo

**Tarifas versionadas**:
Tablas de potencia e impuestos vigentes por rango de fechas, aplicadas según la **Fecha de emisión** sin extrapolación a ejercicios no recogidos.
_Avoid_: tarifas actuales, tipos por defecto

**CSV de detalle horario**:
Fichero generado junto al fichero de entrada con el consumo, el **Precio PVPC** y el coste de cada **Intervalo horario**.
_Avoid_: informe, exportación

# Plan de desarrollo: estimador de factura eléctrica PVPC

## Objetivo y alcance

Aplicación Java de consola que estima una factura residencial **PVPC 2.0TD para la Península**, usando consumos horarios de un CSV y precios horarios históricos de ESIOS. El cálculo desglosará energía, potencia, alquiler de contador (si procede), impuesto eléctrico, IVA y total. Mantendrá además la opción de consultar el último precio horario PVPC publicado para la hora actual.

Es una estimación de los conceptos recurrentes acordados; no pretende reproducir cargos personales o no recurrentes de cualquier comercializadora.

## Decisiones acordadas

- **Ubicación:** Península en la primera versión. La ubicación y las reglas de periodos deberán quedar desacopladas para poder añadir otros territorios después.
- **Tarifa:** PVPC 2.0TD.
- **CSV como fuente del periodo:** el usuario no introduce fechas por separado. Cada fila tiene un timestamp con offset y consumo en kWh. El timestamp señala el **inicio** del intervalo horario. El primer registro inicia la factura; el intervalo termina una hora después del timestamp del último registro. Deben existir todas las horas consecutivas del periodo; el cambio horario debe representarse con offsets que distingan los intervalos repetidos.
- **Formato inválido:** se rechaza el CSV con un error que identifica la fila o intervalo y explica el problema.
- **Fecha de emisión:** se pide al usuario por separado (formato `AAAA-MM-DD`) para determinar los tipos fiscales aplicables; no altera el periodo de consumo, que continúa derivándose del CSV.
- **Potencia:** el usuario introduce la potencia contratada P1 y P2, en kW. Se considera constante en todo el periodo en la primera versión. El cálculo de potencias diferentes por tramos de vigencia queda pendiente para una versión futura.
- **Alquiler del contador:** el usuario indica si se alquila. Si corresponde, introduce su precio real en €/día **antes de impuestos**. El programa lo prorratea para el periodo y lo incluye en IVA, no en la base del impuesto eléctrico.
- **Normativa económica:** los precios regulados y tipos de impuestos se seleccionan según su vigencia temporal a partir de tablas oficiales versionadas; no se usan constantes actuales para facturas históricas. La primera tabla cubre 2025–2026; para otras fechas se informa que falta tarifa en vez de extrapolar.
- **Resultado:** resumen en consola por concepto y CSV de detalle horario con timestamp, consumo, precio PVPC y coste de energía. Se mantiene la opción `--actual` para consultar el último precio horario publicado.
- **Exclusiones:** autoconsumo y excedentes, descuentos y beneficios del bono social, financiación del bono social, servicios adicionales y ajustes no recurrentes.
- **Fuentes para auditoría:** ESIOS para PVPC; BOE/CNMC para peajes y cargos de potencia; normativa oficial/AEAT para impuestos. Las fuentes y periodos cubiertos se documentan junto a los datos tarifarios.

## Fórmulas y reglas del cálculo

### Energía

Para cada hora `h`:

`coste_energia_h = consumo_kWh_h × precio_PVPC_euros_por_kWh_h`

El precio ESIOS se obtiene del indicador PVPC 1001 para el geo de Península y se convierte de €/MWh a €/kWh. El indicador ya representa el término de energía PVPC: no se vuelven a sumar peajes o cargos de energía.

### Potencia

Se aplica el precio PVPC regulado anual de cada periodo a la potencia contratada correspondiente y se prorratea por los días de facturación, considerando 365 o 366 días por año natural según corresponda. El término comprende peajes, cargos y el margen fijo de comercialización PVPC aplicable a P1. Si una factura cruza un cambio anual de tarifa, se divide el cálculo según las fechas de vigencia.

### Impuestos y alquiler

- Impuesto Especial sobre la Electricidad: se aplica sobre los términos de energía y potencia, excluyendo el alquiler del contador; se respetan el tipo y el mínimo por MWh aplicables.
- Alquiler del contador: se calcula con el precio diario antes de impuestos introducido por el usuario.
- IVA: se aplica sobre los conceptos que legalmente forman su base, incluyendo el impuesto eléctrico y el alquiler del contador.
- Los tipos y reglas temporales de ambos impuestos se seleccionan usando la fecha de emisión introducida por el usuario, que es independiente del intervalo de consumo del CSV.
- Se conserva precisión decimal durante las operaciones y se redondean las líneas del desglose a céntimos según la regla definida para la factura estimada.

## Fases

1. **Ajustar el modelo de entrada:** actualizar el CSV para que defina un intervalo variable; pedir potencia P1/P2, fecha de emisión y si el contador está alquilado y su importe diario antes de impuestos cuando proceda.
2. **Validar el CSV:** encabezados y unidades, timestamps ISO-8601 con offset, orden cronológico, intervalos horarios exactos, continuidad, duplicados y cambios DST. Inferir inicio y fin exclusivo del periodo.
3. **Tarifas oficiales por vigencia:** crear el proveedor de tablas de peajes/cargos/margen PVPC con fuente, fecha de vigencia y validaciones. Fallar claramente si no existe tarifa oficial para alguna fecha, sin extrapolar silenciosamente.
4. **Consulta de ESIOS:** recuperar todos los precios PVPC 1001 de las horas cubiertas por el CSV; validar geografía, cobertura y unidades. Mantener el modo demo, claramente etiquetado como ficticio.
5. **Calcular términos:** coste horario de energía, potencia P1/P2 prorrateada por vigencia anual y alquiler diario opcional.
6. **Aplicar impuestos:** implementar bases, tipos y reglas según la fecha de emisión y las condiciones oficiales vigentes.
7. **Emitir resultados:** mostrar desglose monetario por energía, potencia P1/P2, alquiler, impuesto eléctrico, IVA y total; generar CSV horario de detalle con nombre derivado del CSV de entrada, evitando sobrescribir ficheros existentes.
8. **Pruebas:** cubrir fechas parciales, años bisiestos y cambios de año, DST, CSV mal formado/incompleto, tarifas sin cobertura, fórmulas, redondeo, reglas fiscales, ESIOS y generación de detalle.
9. **Documentar y empaquetar:** instrucciones Maven, formato CSV, configuración segura del token `.env`, fuentes oficiales de tarifas, limitaciones y ejecución demo.

## Criterios de aceptación

- El periodo se deriva del primer y último registro horario; no se pide mes ni fecha por separado.
- CSV incorrecto, incompleto, desordenado o con horas ambiguas produce un error comprensible y no un total parcial silencioso.
- Cada consumo se empareja con el PVPC de su intervalo exacto.
- P1/P2 se calculan con tarifa oficial aplicable y potencia constante según el supuesto inicial.
- Alquiler, si existe, se calcula desde €/día antes de impuestos.
- Impuesto eléctrico e IVA aplican sus reglas y valores vigentes correctamente.
- El resultado muestra desglose y total, y el detalle horario queda en otro CSV sin sobrescribir datos.
- La ubicación y el proveedor tarifario quedan desacoplados para futuras regiones.
- `mvn test` y `mvn package` terminan correctamente; la demo permite probar el flujo sin token.

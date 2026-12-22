package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.BillingPeriod;
import es.iesluisbraille.sostenibilidad.model.ConsumptionEntry;

import java.util.List;

/** Validación de la continuidad horaria e inferencia del periodo facturado. */
public interface BillingPeriodValidator {
    BillingPeriod validate(List<ConsumptionEntry> entries);
}

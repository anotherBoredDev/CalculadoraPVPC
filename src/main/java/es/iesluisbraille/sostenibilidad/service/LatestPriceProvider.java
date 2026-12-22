package es.iesluisbraille.sostenibilidad.service;

import es.iesluisbraille.sostenibilidad.model.LatestPublishedPrice;

import java.io.IOException;

/** Fuente del último precio PVPC horario ya publicado. */
public interface LatestPriceProvider {
    LatestPublishedPrice fetchLatestPublishedPrice() throws IOException, InterruptedException;
}

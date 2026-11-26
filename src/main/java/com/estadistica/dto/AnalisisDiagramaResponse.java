
package com.estadistica.dto;

import java.util.List;

public record AnalisisDiagramaResponse(
        List<PuntoFrecuenciaDTO> frecuencias,
        int totalDatos,
        double media,
        double mediana,
        List<Double> modas,
        double minimo,
        double maximo
) {
}

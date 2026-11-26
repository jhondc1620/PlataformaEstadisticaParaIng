
package com.estadistica.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.estadistica.dto.AnalisisDiagramaResponse;
import com.estadistica.dto.PuntoFrecuenciaDTO;

@Service
public class DiagramaPuntosService {

    public AnalisisDiagramaResponse analizar(List<Double> datos) {

        validarDatos(datos);

        // Contar las frecuencias de cada valor
        TreeMap<Double, Integer> conteos = new TreeMap<>();

        double suma = 0;

        for (Double dato : datos) {
            conteos.merge(dato, 1, Integer::sum);
            suma += dato;
        }

        // Ordenar los datos
        List<Double> ordenados = new ArrayList<>(datos);
        Collections.sort(ordenados);

        // Construir la tabla de frecuencias
        List<PuntoFrecuenciaDTO> frecuencias = new ArrayList<>();

        int frecuenciaMaxima = 0;

        for (Map.Entry<Double, Integer> entrada : conteos.entrySet()) {

            frecuencias.add(
                new PuntoFrecuenciaDTO(
                    entrada.getKey(),
                    entrada.getValue()
                )
            );

            frecuenciaMaxima = Math.max(
                frecuenciaMaxima,
                entrada.getValue()
            );
        }

        // Calcular las modas
        List<Double> modas = new ArrayList<>();

        if (frecuenciaMaxima > 1) {

            for (Map.Entry<Double, Integer> entrada : conteos.entrySet()) {

                if (entrada.getValue() == frecuenciaMaxima) {
                    modas.add(entrada.getKey());
                }
            }
        }

        // Calcular la mediana
        int n = ordenados.size();

        double mediana;

        if (n % 2 == 1) {

            mediana = ordenados.get(n / 2);

        } else {

            mediana = (
                ordenados.get(n / 2 - 1)
                + ordenados.get(n / 2)
            ) / 2.0;
        }

        // Construir respuesta
        return new AnalisisDiagramaResponse(
            frecuencias,
            n,
            suma / n,
            mediana,
            modas,
            ordenados.get(0),
            ordenados.get(n - 1)
        );
    }

    // Validación de los datos ingresados
    private void validarDatos(List<Double> datos) {

        if (datos == null || datos.isEmpty()) {
            throw new IllegalArgumentException(
                "Ingresa al menos un dato."
            );
        }

        if (datos.size() > 100) {
            throw new IllegalArgumentException(
                "Puedes analizar máximo 100 datos por vez."
            );
        }

        for (Double dato : datos) {

            if (dato == null || !Double.isFinite(dato)) {

                throw new IllegalArgumentException(
                    "Todos los valores deben ser números válidos."
                );
            }
        }
    }
}

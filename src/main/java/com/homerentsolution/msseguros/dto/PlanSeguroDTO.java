package com.homerentsolution.msseguros.dto;

import com.homerentsolution.msseguros.model.PlanSeguro;

// Un plan de seguro tal como se muestra en la página
public record PlanSeguroDTO(String tipo, String nombre, Double cobertura, Double precioNoche) {

    public static PlanSeguroDTO desde(PlanSeguro plan) {
        return new PlanSeguroDTO(plan.getTipo(), plan.getNombre(), plan.getCobertura(), plan.getPrecioNoche());
    }
}
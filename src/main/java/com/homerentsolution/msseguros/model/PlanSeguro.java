package com.homerentsolution.msseguros.model;

// Planes de seguro que se pueden contratar para una reserva.
// La cobertura y el precio por noche los fija el plan: el cliente solo elige cuál.
public enum PlanSeguro {

    BASICO("basico", "Básico", 500_000.0, 3_000.0),
    PREMIUM("premium", "Premium", 1_500_000.0, 7_000.0);

    private final String tipo;
    private final String nombre;
    private final double cobertura;
    private final double precioNoche;

    PlanSeguro(String tipo, String nombre, double cobertura, double precioNoche) {
        this.tipo = tipo;
        this.nombre = nombre;
        this.cobertura = cobertura;
        this.precioNoche = precioNoche;
    }

    public String getTipo() {
        return tipo;
    }

    public String getNombre() {
        return nombre;
    }

    public double getCobertura() {
        return cobertura;
    }

    public double getPrecioNoche() {
        return precioNoche;
    }

    // "premium" o "Premium" → PREMIUM; cualquier otro valor es un error
    public static PlanSeguro desde(String tipo) {
        for (PlanSeguro plan : values()) {
            if (plan.tipo.equalsIgnoreCase(tipo)) {
                return plan;
            }
        }
        throw new RuntimeException("Tipo de seguro inválido");
    }
}

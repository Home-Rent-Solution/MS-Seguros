package com.homerentsolution.msseguros.config;

import com.homerentsolution.msseguros.model.PlanSeguro;
import com.homerentsolution.msseguros.model.Seguro;
import com.homerentsolution.msseguros.repository.SeguroRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class DataInitializer {

    private static final Logger log =
            LoggerFactory.getLogger(DataInitializer.class);

    // Un seguro de ejemplo: Premium para la reserva 2 de MS-Reservas (confirmada,
    // del 21-12-2026 al 31-01-2027 = 41 noches). La reserva 1 queda sin seguro para probar.
    @Bean
    CommandLineRunner initDatabase(
            SeguroRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                PlanSeguro plan = PlanSeguro.PREMIUM;
                int noches = 41;
                Seguro seguro = new Seguro();
                seguro.setTipo(plan.getTipo());
                seguro.setCobertura(plan.getCobertura());
                seguro.setNoches(noches);
                seguro.setPrecio(noches * plan.getPrecioNoche());
                seguro.setIdReserva(2L);
                repository.save(seguro);
                log.info("Datos iniciales de seguros cargados");
            }
        };
    }
}
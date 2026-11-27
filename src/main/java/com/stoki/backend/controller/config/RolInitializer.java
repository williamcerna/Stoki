
package com.stoki.backend.config;

import com.stoki.backend.entity.Rol;
import com.stoki.backend.repository.RolRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RolInitializer {

    @Bean
    public CommandLineRunner inicializarRoles(
            RolRepository rolRepository) {

        return args -> {

            // Crear rol ADMINISTRADOR si no existe
            if (!rolRepository.existsByNombreIgnoreCase(
                    "ADMINISTRADOR")) {

                Rol administrador = new Rol();

                administrador.setNombre("ADMINISTRADOR");
                administrador.setDescripcion(
                        "Gestiona el negocio, usuarios y operaciones"
                );
                administrador.setActivo(true);

                rolRepository.save(administrador);
            }

            // Crear rol VENDEDOR si no existe
            if (!rolRepository.existsByNombreIgnoreCase(
                    "VENDEDOR")) {

                Rol vendedor = new Rol();

                vendedor.setNombre("VENDEDOR");
                vendedor.setDescripcion(
                        "Registra ventas y consulta información autorizada"
                );
                vendedor.setActivo(true);

                rolRepository.save(vendedor);
            }
        };
    }
}


package com.estadistica.config;

import com.estadistica.model.Usuario;
import com.estadistica.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Bean
    CommandLineRunner crearAdministrador(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {
            String correo = "admin@estadistica.com";

            if (usuarioRepository.findByCorreoIgnoreCase(correo).isEmpty()) {
                Usuario admin = new Usuario();

                admin.setNombre("Administrador");
                admin.setCorreo(correo);
                admin.setPassword(
                    passwordEncoder.encode("Admin2026*")
                );
                admin.setRol("ADMIN");

                usuarioRepository.save(admin);

                System.out.println(
                    "Administrador creado correctamente."
                );
            }
        };
    }
}

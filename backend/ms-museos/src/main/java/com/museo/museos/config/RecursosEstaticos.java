package com.museo.museos.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * Publica las imágenes como archivos:
 *  - /imagenes/** → las 10 imágenes de prueba en src/main/resources/static/imagenes (Spring lo hace solo)
 *  - /uploads/**  → las que sube el Investigador, guardadas en la carpeta app.carpeta-imagenes
 */
@Configuration
public class RecursosEstaticos implements WebMvcConfigurer {

    private final String carpeta;

    public RecursosEstaticos(@Value("${app.carpeta-imagenes}") String carpeta) {
        this.carpeta = carpeta;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registro) {
        String ubicacion = Paths.get(carpeta).toAbsolutePath().normalize().toUri().toString();
        registro.addResourceHandler("/uploads/**")
                .addResourceLocations(ubicacion.endsWith("/") ? ubicacion : ubicacion + "/");
    }
}

package com.museo.museos.config;

import com.museo.museos.exception.ArchivoInvalidoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/** Guarda en disco las imágenes que sube el Investigador (carpeta app.carpeta-imagenes). */
@Component
public class AlmacenImagenes {

    /** Tipos aceptados y su extensión. */
    private static final Map<String, String> TIPOS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp"
    );

    private final Path carpeta;

    public AlmacenImagenes(@Value("${app.carpeta-imagenes}") String carpeta) {
        this.carpeta = Paths.get(carpeta).toAbsolutePath().normalize();
    }

    /**
     * Devuelve la ruta relativa que se guarda en la ficha, por ejemplo "uploads/m11_1732800000000.jpg".
     * El nombre lo genera el servidor (nunca se usa el nombre que manda el cliente) para evitar rutas como "../".
     */
    public String guardar(MultipartFile archivo, String prefijo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ArchivoInvalidoException("No llegó ninguna imagen");
        }
        String extension = TIPOS.get(archivo.getContentType());
        if (extension == null) {
            throw new ArchivoInvalidoException("Solo se aceptan imágenes JPG, PNG o WEBP");
        }
        String nombre = prefijo + "_" + System.currentTimeMillis() + extension;
        try (InputStream entrada = archivo.getInputStream()) {
            Files.createDirectories(carpeta);
            Files.copy(entrada, carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la imagen", e);
        }
        return "uploads/" + nombre;
    }
}

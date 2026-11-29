package itch.tpw.service.impl;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.service.FotoStorageService;

@Service
public class FotoStorageServiceImpl implements FotoStorageService {

	private static final long TAMANIO_MAXIMO = 2L * 1024 * 1024;
	private static final Map<String, String> TIPOS_PERMITIDOS = Map.of(
			"image/jpeg", ".jpg",
			"image/png", ".png");

	@Value("${app.imagenes.ruta}")
	private String rutaRaiz;

	@Override
	public String guardar(MultipartFile archivo, String subcarpeta, String prefijo) {
		if (archivo == null || archivo.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Debe enviar una imagen en el campo foto");
		}
		if (archivo.getSize() > TAMANIO_MAXIMO) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La imagen no debe exceder 2MB");
		}
		String extension = TIPOS_PERMITIDOS.get(archivo.getContentType());
		if (extension == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Formato no permitido, solo se aceptan imagenes JPG y PNG");
		}

		// Ademas del tipo declarado, se revisa que el contenido sea un JPG o un PNG
		if (!contenidoCoincide(archivo, extension)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El archivo no es una imagen JPG o PNG valida");
		}

		String nombreArchivo = prefijo + "_" + UUID.randomUUID().toString().substring(0, 8) + extension;

		try {
			Path carpeta = carpeta(subcarpeta);
			Files.createDirectories(carpeta);
			try (InputStream entrada = archivo.getInputStream()) {
				Files.copy(entrada, carpeta.resolve(nombreArchivo), StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"No se pudo guardar la imagen en la carpeta");
		}
		return nombreArchivo;
	}

	@Override
	public byte[] cargar(String subcarpeta, String nombreArchivo) {
		try {
			Path archivo = archivo(subcarpeta, nombreArchivo);
			if (!Files.exists(archivo)) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND,
						"La imagen no se encuentra en la carpeta: " + nombreArchivo);
			}
			return Files.readAllBytes(archivo);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la imagen");
		}
	}

	@Override
	public void eliminar(String subcarpeta, String nombreArchivo) {
		if (nombreArchivo == null || nombreArchivo.isBlank()) {
			return;
		}
		try {
			Files.deleteIfExists(archivo(subcarpeta, nombreArchivo));
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"No se pudo eliminar la imagen de la carpeta");
		}
	}

	// Compara los primeros bytes del archivo con la firma de un JPG o de un PNG
	private boolean contenidoCoincide(MultipartFile archivo, String extension) {
		byte[] inicio;
		try (InputStream entrada = archivo.getInputStream()) {
			inicio = entrada.readNBytes(8);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la imagen enviada");
		}
		if (".jpg".equals(extension)) {
			return inicio.length >= 3 && (inicio[0] & 0xFF) == 0xFF && (inicio[1] & 0xFF) == 0xD8
					&& (inicio[2] & 0xFF) == 0xFF;
		}
		byte[] firmaPng = { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A };
		return inicio.length >= 8 && Arrays.equals(Arrays.copyOf(inicio, 8), firmaPng);
	}

	private Path carpeta(String subcarpeta) {
		return Paths.get(rutaRaiz, subcarpeta).toAbsolutePath().normalize();
	}

	// Resuelve el archivo y verifica que siga dentro de la carpeta
	private Path archivo(String subcarpeta, String nombreArchivo) {
		Path carpeta = carpeta(subcarpeta);
		Path archivo = carpeta.resolve(nombreArchivo).normalize();
		if (!archivo.startsWith(carpeta)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo no valido");
		}
		return archivo;
	}
}

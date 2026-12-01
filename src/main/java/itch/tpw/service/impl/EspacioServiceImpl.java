package itch.tpw.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.dto.EspacioDto;
import itch.tpw.entity.EstadoEspacio;
import itch.tpw.entity.Espacio;
import itch.tpw.mapper.EspacioMapper;
import itch.tpw.repository.EspacioRepository;
import itch.tpw.service.EspacioService;
import itch.tpw.service.FotoStorageService;
import itch.tpw.service.TipoEspacioService;
import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class EspacioServiceImpl implements EspacioService {

	private static final Integer ACTIVO = 1;
	private static final Integer INACTIVO = 0;
	private static final int CAPACIDAD_MINIMA = 5;
	private static final int CAPACIDAD_MAXIMA = 10000;
	// Minimo de caracteres para nombre y ubicacion ("A" o "5" no identifican un lugar)
	private static final int TEXTO_MINIMO = 3;

	// Letras (con acentos y enie), numeros, espacios y algunos signos
	private static final Pattern NOMBRE_VALIDO = Pattern.compile("^[\\p{L}\\p{N} .,#()/&'-]+$");
	private static final String CARPETA_FOTOS = "fotos_espacios";

	private EspacioRepository espacioRepository;
	private FotoStorageService fotoStorageService;
	private TipoEspacioService tipoEspacioService;

	@Override
	public EspacioDto createEspacio(EspacioDto espacioDto) {
		validarDatos(espacioDto);
		String nombre = espacioDto.getNombre().trim();


		Optional<Espacio> existente = espacioRepository.findByNombreIgnoreCase(nombre);
		if (existente.isPresent()) {
			Espacio espacio = existente.get();
			if (ACTIVO.equals(espacio.getEstatus())) {
				throw new ResponseStatusException(
						HttpStatus.CONFLICT, "Ya existe un espacio con el nombre: " + nombre);
			}
			// Existe inactivo: se reactiva y se actualizan sus campos (la foto no cambia)
			espacioDto.setTipo(tipoEspacioService.validarClave(espacioDto.getTipo(), espacio.getTipo()));
			copiarCampos(espacio, espacioDto, nombre);
			espacio.setEstatus(ACTIVO);
			return EspacioMapper.mapToEspacioDto(espacioRepository.save(espacio));
		}

		espacioDto.setTipo(tipoEspacioService.validarClave(espacioDto.getTipo(), null));
		Espacio espacio = new Espacio();
		copiarCampos(espacio, espacioDto, nombre);
		espacio.setEstatus(ACTIVO);
		Espacio savedEspacio = espacioRepository.save(espacio);
		return EspacioMapper.mapToEspacioDto(savedEspacio);
	}

	@Override
	public EspacioDto getEspacioById(Long id) {
		Espacio espacio = espacioRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "El espacio no existe con el ID: " + id));
		return EspacioMapper.mapToEspacioDto(espacio);
	}

	@Override
	public List<EspacioDto> getAllEspacios(boolean incluirInactivos) {
		// Por defecto solo los activos; con incluirInactivos tambien los de estatus 0
		List<Espacio> espacios = incluirInactivos
				? espacioRepository.findAll()
				: espacioRepository.findByEstatus(ACTIVO);
		return espacios.stream()
				.map(EspacioMapper::mapToEspacioDto)
				.collect(Collectors.toList());
	}

	@Override
	public List<EspacioDto> buscarEspaciosPorNombre(String nombre, boolean incluirInactivos) {
		String texto = nombre.trim();
		// Por defecto solo los activos; con incluirInactivos tambien los de estatus 0
		List<Espacio> espacios = incluirInactivos
				? espacioRepository.findByNombreContainingIgnoreCase(texto)
				: espacioRepository.findByNombreContainingIgnoreCaseAndEstatus(texto, ACTIVO);
		return espacios.stream()
				.map(EspacioMapper::mapToEspacioDto)
				.collect(Collectors.toList());
	}

	@Override
	public EspacioDto updateEspacio(Long id, EspacioDto updateEspacio) {
		Espacio espacio = buscarActivo(id);

		validarDatos(updateEspacio);
		String nombre = updateEspacio.getNombre().trim();

		Optional<Espacio> mismoNombre = espacioRepository.findByNombreIgnoreCase(nombre);
		if (mismoNombre.isPresent() && !mismoNombre.get().getId().equals(id)) {
			if (!ACTIVO.equals(mismoNombre.get().getEstatus())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Existe un espacio dado de baja con el nombre: " + nombre
								+ ". Registrelo de nuevo (POST) para reactivarlo o use otro nombre");
			}
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Ya existe un espacio con el nombre: " + nombre);
		}

		updateEspacio.setTipo(tipoEspacioService.validarClave(updateEspacio.getTipo(), espacio.getTipo()));
		copiarCampos(espacio, updateEspacio, nombre);

		Espacio updated = espacioRepository.save(espacio);
		return EspacioMapper.mapToEspacioDto(updated);
	}

	@Override
	public void deleteEspacio(Long id) {
		Espacio espacio = buscarActivo(id);

		// Borrado logico: no se elimina de la base, solo cambia el estatus (la foto se conserva)
		espacio.setEstatus(INACTIVO);
		espacioRepository.save(espacio);
	}

	@Override
	public EspacioDto subirFoto(Long id, MultipartFile foto) {
		Espacio espacio = buscarActivo(id);

		String fotoAnterior = espacio.getFotoLugar();
		String nombreArchivo = fotoStorageService.guardar(foto, CARPETA_FOTOS, "espacio_" + id);

		espacio.setFotoLugar(nombreArchivo);
		Espacio guardado = espacioRepository.save(espacio);

		// Si ya tenia foto, la anterior se reemplaza y se borra de la carpeta
		fotoStorageService.eliminar(CARPETA_FOTOS, fotoAnterior);

		return EspacioMapper.mapToEspacioDto(guardado);
	}

	@Override
	public byte[] getFoto(Long id) {
		Espacio espacio = espacioRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "El espacio no existe con el ID: " + id));

		if (espacio.getFotoLugar() == null) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND, "El espacio no tiene foto con el ID: " + id);
		}
		return fotoStorageService.cargar(CARPETA_FOTOS, espacio.getFotoLugar());
	}

	@Override
	public void deleteFoto(Long id) {
		Espacio espacio = buscarActivo(id);

		if (espacio.getFotoLugar() == null) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND, "El espacio no tiene foto con el ID: " + id);
		}

		fotoStorageService.eliminar(CARPETA_FOTOS, espacio.getFotoLugar());
		espacio.setFotoLugar(null);
		espacioRepository.save(espacio);
	}

	// Un espacio inactivo se trata como inexistente para PUT, DELETE y la foto (subir o quitar)
	private Espacio buscarActivo(Long id) {
		Espacio espacio = espacioRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "El espacio no existe con el ID: " + id));
		if (!ACTIVO.equals(espacio.getEstatus())) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND, "El espacio no existe con el ID: " + id);
		}
		return espacio;
	}

	// Copia los campos editables; estado queda DISPONIBLE y esAlAireLibre en false si no se envian
	private void copiarCampos(Espacio espacio, EspacioDto dto, String nombre) {
		espacio.setNombre(nombre);
		espacio.setTipo(dto.getTipo());
		espacio.setCapacidad(dto.getCapacidad());
		if (dto.getEsAlAireLibre() != null) {
			espacio.setEsAlAireLibre(dto.getEsAlAireLibre());
		} else if (espacio.getEsAlAireLibre() == null) {
			espacio.setEsAlAireLibre(Boolean.FALSE);
		}
		espacio.setUbicacionFisica(dto.getUbicacionFisica());
		if (dto.getEstado() != null) {
			espacio.setEstado(dto.getEstado());
		} else if (espacio.getEstado() == null) {
			espacio.setEstado(EstadoEspacio.DISPONIBLE);
		}
	}

	private void validarDatos(EspacioDto espacioDto) {
		if (espacioDto.getNombre() == null || espacioDto.getNombre().isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "El nombre del espacio es obligatorio");
		}
		String nombre = espacioDto.getNombre().trim();
		if (nombre.length() > 100) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "El nombre no debe exceder 100 caracteres");
		}
		if (!NOMBRE_VALIDO.matcher(nombre).matches()) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "El nombre solo admite letras, numeros, espacios y los signos . , # ( ) / & ' -");
		}
		if (nombre.codePoints().noneMatch(Character::isLetter)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "El nombre debe incluir al menos una letra");
		}
		if (nombre.length() < TEXTO_MINIMO) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "El nombre debe tener al menos " + TEXTO_MINIMO + " caracteres");
		}
		// (30 nov 2026) Antes el tipo se revisaba aqui contra el enum:
		// if (espacioDto.getTipo() == null) { ... "El tipo del espacio es obligatorio (AULA, AUDITORIO, CANCHA o LABORATORIO)" }
		// Ahora lo revisa TipoEspacioService.validarClave contra los tipos activos de la tabla tipo_espacio
		if (espacioDto.getCapacidad() == null || espacioDto.getCapacidad() < CAPACIDAD_MINIMA) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La capacidad del espacio debe ser de al menos " + CAPACIDAD_MINIMA);
		}
		if (espacioDto.getCapacidad() > CAPACIDAD_MAXIMA) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La capacidad del espacio no debe exceder " + CAPACIDAD_MAXIMA);
		}
		// Antes la ubicacion era opcional (solo se revisaba si venia):
		// String ubicacion = espacioDto.getUbicacionFisica();
		// if (ubicacion != null && ubicacion.length() > 150) { ... }
		// if (ubicacion != null && !ubicacion.isBlank() && !NOMBRE_VALIDO.matcher(ubicacion.trim()).matches()) { ... }
		// Ahora es obligatoria: un espacio sin ubicacion (o con "5") no le sirve al organizador ni a los asistentes
		if (espacioDto.getUbicacionFisica() == null || espacioDto.getUbicacionFisica().isBlank()) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La ubicacion fisica del espacio es obligatoria");
		}
		String ubicacion = espacioDto.getUbicacionFisica().trim();
		if (ubicacion.length() > 150) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La ubicacion fisica no debe exceder 150 caracteres");
		}
		if (ubicacion.length() < TEXTO_MINIMO) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La ubicacion fisica debe tener al menos " + TEXTO_MINIMO + " caracteres");
		}
		if (!NOMBRE_VALIDO.matcher(ubicacion).matches()) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La ubicacion fisica solo admite letras, numeros, espacios y los signos . , # ( ) / & ' -");
		}
		if (ubicacion.codePoints().noneMatch(Character::isLetter)) {
			throw new ResponseStatusException(
					HttpStatus.BAD_REQUEST, "La ubicacion fisica debe incluir al menos una letra");
		}
	}
}

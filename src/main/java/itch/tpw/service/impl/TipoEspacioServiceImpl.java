package itch.tpw.service.impl;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import itch.tpw.dto.TipoEspacioDto;
import itch.tpw.entity.TipoEspacio;
import itch.tpw.repository.EspacioRepository;
import itch.tpw.repository.TipoEspacioRepository;
import itch.tpw.service.TipoEspacioService;
import lombok.AllArgsConstructor;

// CRUD de los tipos de espacio (aula, auditorio, explanada...). Mismas reglas que los espacios:
// borrado logico, y si se registra un nombre que existe dado de baja, se reactiva.
@Service
@AllArgsConstructor
public class TipoEspacioServiceImpl implements TipoEspacioService {

	private static final Integer ACTIVO = 1;
	private static final Integer INACTIVO = 0;
	private static final int NOMBRE_MINIMO = 3;
	private static final int NOMBRE_MAXIMO = 50;
	private static final int DESCRIPCION_MAXIMA = 150;
	// Letras (con acentos y enie), numeros y espacios: el nombre se convierte en la clave
	private static final Pattern NOMBRE_VALIDO = Pattern.compile("^[\\p{L}\\p{N} ]+$");
	private static final Pattern DESCRIPCION_VALIDA = Pattern.compile("^[\\p{L}\\p{N} .,;:#()/&'\"!?¿¡-]+$");

	private TipoEspacioRepository tipoRepository;
	private EspacioRepository espacioRepository;

	@Override
	public TipoEspacioDto createTipo(TipoEspacioDto tipoDto) {
		String nombre = validarNombre(tipoDto.getNombre());
		String descripcion = validarDescripcion(tipoDto.getDescripcion());
		String clave = claveDe(nombre);

		Optional<TipoEspacio> existente = buscarPorNombreOClave(nombre, clave);
		if (existente.isPresent()) {
			TipoEspacio tipo = existente.get();
			if (ACTIVO.equals(tipo.getEstatus())) {
				throw new ResponseStatusException(
						HttpStatus.CONFLICT, "Ya existe un tipo de espacio con el nombre: " + tipo.getNombre());
			}
			// Existe dado de baja: se reactiva con el nombre y la descripcion nuevos (la clave no cambia)
			tipo.setNombre(nombre);
			tipo.setDescripcion(descripcion);
			tipo.setEstatus(ACTIVO);
			return aDto(tipoRepository.save(tipo));
		}

		TipoEspacio tipo = new TipoEspacio(null, clave, nombre, descripcion, ACTIVO);
		return aDto(tipoRepository.save(tipo));
	}

	@Override
	public TipoEspacioDto getTipoById(Long id) {
		return aDto(buscar(id));
	}

	@Override
	public List<TipoEspacioDto> getAllTipos(boolean incluirInactivos) {
		List<TipoEspacio> tipos = incluirInactivos
				? tipoRepository.findAllByOrderByNombreAsc()
				: tipoRepository.findByEstatusOrderByNombreAsc(ACTIVO);
		return tipos.stream().map(this::aDto).collect(Collectors.toList());
	}

	// Solo cambian el nombre y la descripcion: la clave queda igual para no tocar los espacios que ya la usan
	@Override
	public TipoEspacioDto updateTipo(Long id, TipoEspacioDto tipoDto) {
		TipoEspacio tipo = buscarActivo(id);
		String nombre = validarNombre(tipoDto.getNombre());
		String descripcion = validarDescripcion(tipoDto.getDescripcion());

		Optional<TipoEspacio> mismoNombre = buscarPorNombreOClave(nombre, claveDe(nombre));
		if (mismoNombre.isPresent() && !mismoNombre.get().getId().equals(id)) {
			if (!ACTIVO.equals(mismoNombre.get().getEstatus())) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Existe un tipo de espacio dado de baja con el nombre: " + mismoNombre.get().getNombre()
								+ ". Registrelo de nuevo (POST) para reactivarlo o use otro nombre");
			}
			throw new ResponseStatusException(
					HttpStatus.CONFLICT, "Ya existe un tipo de espacio con el nombre: " + mismoNombre.get().getNombre());
		}

		tipo.setNombre(nombre);
		tipo.setDescripcion(descripcion);
		return aDto(tipoRepository.save(tipo));
	}

	// Borrado logico. No se permite si algun espacio activo lo usa (primero hay que cambiarles el tipo)
	@Override
	public void deleteTipo(Long id) {
		TipoEspacio tipo = buscarActivo(id);
		long enUso = espacioRepository.countByTipoAndEstatus(tipo.getClave(), ACTIVO);
		if (enUso > 0) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"No se puede dar de baja el tipo " + tipo.getNombre() + ": "
							+ (enUso == 1 ? "lo usa 1 espacio activo" : "lo usan " + enUso + " espacios activos")
							+ ". Cambia primero su tipo");
		}
		tipo.setEstatus(INACTIVO);
		tipoRepository.save(tipo);
	}

	@Override
	public String validarClave(String clave, String claveActual) {
		if (clave == null || clave.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El tipo del espacio es obligatorio (" + clavesActivas() + ")");
		}
		String normalizada = clave.trim().toUpperCase(Locale.ROOT);
		// Un espacio que ya tenia un tipo dado de baja lo puede conservar al editarse
		if (normalizada.equals(claveActual)) {
			return normalizada;
		}
		Optional<TipoEspacio> tipo = tipoRepository.findByClave(normalizada);
		if (tipo.isEmpty() || !ACTIVO.equals(tipo.get().getEstatus())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El tipo de espacio no existe o esta dado de baja: " + clave.trim()
							+ ". Tipos validos: " + clavesActivas());
		}
		return normalizada;
	}

	// "Área verde" -> "AREA_VERDE": sin acentos, en mayusculas y con _ en lugar de espacios
	static String claveDe(String nombre) {
		String sinAcentos = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return sinAcentos.trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_").replaceAll("^_|_$", "");
	}

	private Optional<TipoEspacio> buscarPorNombreOClave(String nombre, String clave) {
		Optional<TipoEspacio> porNombre = tipoRepository.findByNombreIgnoreCase(nombre);
		return porNombre.isPresent() ? porNombre : tipoRepository.findByClave(clave);
	}

	private String clavesActivas() {
		return tipoRepository.findByEstatusOrderByNombreAsc(ACTIVO).stream()
				.map(TipoEspacio::getClave)
				.collect(Collectors.joining(", "));
	}

	private TipoEspacio buscar(Long id) {
		return tipoRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(
						HttpStatus.NOT_FOUND, "El tipo de espacio no existe con el ID: " + id));
	}

	// Un tipo inactivo se trata como inexistente para PUT y DELETE
	private TipoEspacio buscarActivo(Long id) {
		TipoEspacio tipo = buscar(id);
		if (!ACTIVO.equals(tipo.getEstatus())) {
			throw new ResponseStatusException(
					HttpStatus.NOT_FOUND, "El tipo de espacio no existe con el ID: " + id);
		}
		return tipo;
	}

	private String validarNombre(String valor) {
		if (valor == null || valor.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del tipo de espacio es obligatorio");
		}
		String nombre = valor.trim().replaceAll("\\s+", " ");
		if (nombre.length() < NOMBRE_MINIMO) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El nombre del tipo debe tener al menos " + NOMBRE_MINIMO + " caracteres");
		}
		if (nombre.length() > NOMBRE_MAXIMO) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El nombre del tipo no debe exceder " + NOMBRE_MAXIMO + " caracteres");
		}
		if (!NOMBRE_VALIDO.matcher(nombre).matches() || nombre.codePoints().noneMatch(Character::isLetter)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El nombre del tipo solo admite letras, numeros y espacios, con al menos una letra");
		}
		return nombre;
	}

	// Opcional: vacia se guarda como null
	private String validarDescripcion(String valor) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String descripcion = valor.trim();
		if (descripcion.length() > DESCRIPCION_MAXIMA) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La descripcion no debe exceder " + DESCRIPCION_MAXIMA + " caracteres");
		}
		if (!DESCRIPCION_VALIDA.matcher(descripcion).matches()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"La descripcion tiene caracteres no permitidos");
		}
		return descripcion;
	}

	private TipoEspacioDto aDto(TipoEspacio tipo) {
		long espacios = espacioRepository.countByTipoAndEstatus(tipo.getClave(), ACTIVO);
		return new TipoEspacioDto(tipo.getId(), tipo.getClave(), tipo.getNombre(), tipo.getDescripcion(),
				tipo.getEstatus(), espacios);
	}
}

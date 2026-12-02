package itch.tpw.controller;

import java.time.Duration;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import itch.tpw.dto.EspacioDto;
import itch.tpw.service.EspacioService;
import lombok.AllArgsConstructor;

@RestController
// @CrossOrigin("*") (29 nov 2026) El CORS se configura en config/CorsConfig con la variable CORS_ORIGENES
@AllArgsConstructor
@RequestMapping("/api/v1/espacios")
public class EspacioController {
	private EspacioService espacioService;

	@PostMapping
	public ResponseEntity<EspacioDto> createEspacio(@RequestBody EspacioDto espacioDto) {
		EspacioDto saved = espacioService.createEspacio(espacioDto);
		return new ResponseEntity<>(saved, HttpStatus.CREATED);
	}

	@GetMapping("{id}")
	public ResponseEntity<EspacioDto> getEspacioById(@PathVariable("id") Long id) {
		return ResponseEntity.ok(espacioService.getEspacioById(id));
	}

	// Con todas=true tambien salen los inactivos, pero solo para un ADMINISTRADOR
	@GetMapping
	public ResponseEntity<List<EspacioDto>> getAllEspacios(
			@RequestParam(name = "todas", defaultValue = "false") boolean todas,
			@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok(espacioService.getAllEspacios(puedeVerInactivos(todas, jwt)));
	}

	// Busqueda por nombre: los espacios cuyo nombre contiene el texto
	@GetMapping("buscar/{nombre}")
	public ResponseEntity<List<EspacioDto>> buscarEspaciosPorNombre(
			@PathVariable("nombre") String nombre,
			@RequestParam(name = "todas", defaultValue = "false") boolean todas,
			@AuthenticationPrincipal Jwt jwt) {
		return ResponseEntity.ok(espacioService.buscarEspaciosPorNombre(nombre, puedeVerInactivos(todas, jwt)));
	}

	private boolean puedeVerInactivos(boolean todas, Jwt jwt) {
		return todas && jwt != null && "ADMINISTRADOR".equals(jwt.getClaimAsString("rol"));
	}

	@PutMapping("{id}")
	public ResponseEntity<EspacioDto> updateEspacio(
			@PathVariable("id") Long id,
			@RequestBody EspacioDto updateEspacio) {
		return ResponseEntity.ok(espacioService.updateEspacio(id, updateEspacio));
	}

	// Borrado logico: responde 200 con un mensaje de texto, como los DELETE de las practicas
	@DeleteMapping("{id}")
	public ResponseEntity<String> deleteEspacio(@PathVariable("id") Long id) {
		espacioService.deleteEspacio(id);
		return ResponseEntity.ok("Espacio eliminado correctamente con el ID: " + id);
		//return ResponseEntity.noContent().build();
	}

	@PostMapping(value = "{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<EspacioDto> subirFoto(
			@PathVariable("id") Long id,
			@RequestParam("foto") MultipartFile foto) {
		return ResponseEntity.ok(espacioService.subirFoto(id, foto));
	}

	@PutMapping(value = "{id}/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<EspacioDto> updateFoto(
			@PathVariable("id") Long id,
			@RequestParam("foto") MultipartFile foto) {
		return ResponseEntity.ok(espacioService.subirFoto(id, foto));
	}

	@GetMapping("{id}/foto")
	public ResponseEntity<byte[]> getFoto(@PathVariable("id") Long id) {
		byte[] imagen = espacioService.getFoto(id);
		String nombre = espacioService.getEspacioById(id).getFotoLugar();
		MediaType tipo = nombre.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
		// (2 dic 2026) El navegador puede guardar la foto 1 hora; antes la descargaba completa en cada visita.
		// Cuando se cambia la foto, el front la pide con ?v=... y se descarga la nueva
		return ResponseEntity.ok().contentType(tipo)
				.cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
				.body(imagen);
	}

	@DeleteMapping("{id}/foto")
	public ResponseEntity<String> deleteFoto(@PathVariable("id") Long id) {
		espacioService.deleteFoto(id);
		return ResponseEntity.ok("Foto eliminada correctamente con el ID: " + id);
		//return ResponseEntity.noContent().build();
	}
}

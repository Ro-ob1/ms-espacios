package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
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

import itch.tpw.dto.TipoEspacioDto;
import itch.tpw.service.TipoEspacioService;
import lombok.AllArgsConstructor;

// (30 nov 2026) CRUD de tipos de espacio (pedido por la maestra: poder registrar, por ejemplo, una explanada)
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/tipos-espacio")
public class TipoEspacioController {
	private TipoEspacioService tipoEspacioService;

	@PostMapping
	public ResponseEntity<TipoEspacioDto> createTipo(@RequestBody TipoEspacioDto tipoDto) {
		return new ResponseEntity<>(tipoEspacioService.createTipo(tipoDto), HttpStatus.CREATED);
	}

	@GetMapping("{id}")
	public ResponseEntity<TipoEspacioDto> getTipoById(@PathVariable("id") Long id) {
		return ResponseEntity.ok(tipoEspacioService.getTipoById(id));
	}

	// Con todas=true tambien salen los dados de baja, pero solo para un ADMINISTRADOR
	@GetMapping
	public ResponseEntity<List<TipoEspacioDto>> getAllTipos(
			@RequestParam(name = "todas", defaultValue = "false") boolean todas,
			@AuthenticationPrincipal Jwt jwt) {
		boolean inactivos = todas && jwt != null && "ADMINISTRADOR".equals(jwt.getClaimAsString("rol"));
		return ResponseEntity.ok(tipoEspacioService.getAllTipos(inactivos));
	}

	@PutMapping("{id}")
	public ResponseEntity<TipoEspacioDto> updateTipo(
			@PathVariable("id") Long id,
			@RequestBody TipoEspacioDto tipoDto) {
		return ResponseEntity.ok(tipoEspacioService.updateTipo(id, tipoDto));
	}

	// Borrado logico: responde 200 con un mensaje de texto, como el DELETE de espacios
	@DeleteMapping("{id}")
	public ResponseEntity<String> deleteTipo(@PathVariable("id") Long id) {
		tipoEspacioService.deleteTipo(id);
		return ResponseEntity.ok("Tipo de espacio eliminado correctamente con el ID: " + id);
	}
}

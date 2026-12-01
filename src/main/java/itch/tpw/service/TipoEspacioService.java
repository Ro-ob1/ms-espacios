package itch.tpw.service;

import java.util.List;

import itch.tpw.dto.TipoEspacioDto;

public interface TipoEspacioService {
	TipoEspacioDto createTipo(TipoEspacioDto tipoDto);

	TipoEspacioDto getTipoById(Long id);

	List<TipoEspacioDto> getAllTipos(boolean incluirInactivos);

	TipoEspacioDto updateTipo(Long id, TipoEspacioDto tipoDto);

	void deleteTipo(Long id);

	// Revisa que la clave sea de un tipo activo y la devuelve normalizada (la usa EspacioService)
	String validarClave(String clave, String claveActual);
}

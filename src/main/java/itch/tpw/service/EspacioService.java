package itch.tpw.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import itch.tpw.dto.EspacioDto;

public interface EspacioService {
	EspacioDto createEspacio(EspacioDto espacioDto);

	EspacioDto getEspacioById(Long id);

	List<EspacioDto> getAllEspacios(boolean incluirInactivos);

	List<EspacioDto> buscarEspaciosPorNombre(String nombre, boolean incluirInactivos);

	EspacioDto updateEspacio(Long id, EspacioDto updateEspacio);

	void deleteEspacio(Long id);

	EspacioDto subirFoto(Long id, MultipartFile foto);

	byte[] getFoto(Long id);

	void deleteFoto(Long id);
}

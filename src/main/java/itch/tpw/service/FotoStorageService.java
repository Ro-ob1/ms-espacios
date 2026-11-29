package itch.tpw.service;

import org.springframework.web.multipart.MultipartFile;

public interface FotoStorageService {

	String guardar(MultipartFile archivo, String subcarpeta, String prefijo);

	byte[] cargar(String subcarpeta, String nombreArchivo);

	void eliminar(String subcarpeta, String nombreArchivo);
}

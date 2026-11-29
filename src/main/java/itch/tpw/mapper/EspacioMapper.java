package itch.tpw.mapper;

import itch.tpw.dto.EspacioDto;
import itch.tpw.entity.Espacio;

public class EspacioMapper {
	public static EspacioDto mapToEspacioDto(Espacio espacio) {
		return new EspacioDto(
				espacio.getId(),
				espacio.getNombre(),
				espacio.getFotoLugar(),
				espacio.getTipo(),
				espacio.getCapacidad(),
				espacio.getEsAlAireLibre(),
				espacio.getUbicacionFisica(),
				espacio.getEstado(),
				espacio.getEstatus()
				);
	}

	public static Espacio mapToEspacio(EspacioDto espacioDto) {
		return new Espacio(
				espacioDto.getId(),
				espacioDto.getNombre(),
				espacioDto.getFotoLugar(),
				espacioDto.getTipo(),
				espacioDto.getCapacidad(),
				espacioDto.getEsAlAireLibre(),
				espacioDto.getUbicacionFisica(),
				espacioDto.getEstado(),
				espacioDto.getEstatus()
				);
	}
}

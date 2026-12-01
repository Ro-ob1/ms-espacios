package itch.tpw.dto;

import itch.tpw.entity.EstadoEspacio;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EspacioDto {

	private Long id;
	private String nombre;
	private String fotoLugar;
	// Clave del tipo (AULA, AUDITORIO, EXPLANADA...); ver /api/v1/tipos-espacio
	private String tipo;
	private Integer capacidad;
	private Boolean esAlAireLibre;
	private String ubicacionFisica;
	private EstadoEspacio estado;
	private Integer estatus;
}

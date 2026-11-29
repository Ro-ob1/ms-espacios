package itch.tpw.dto;

import itch.tpw.entity.EstadoEspacio;
import itch.tpw.entity.TipoEspacio;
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
	private TipoEspacio tipo;
	private Integer capacidad;
	private Boolean esAlAireLibre;
	private String ubicacionFisica;
	private EstadoEspacio estado;
	private Integer estatus;
}

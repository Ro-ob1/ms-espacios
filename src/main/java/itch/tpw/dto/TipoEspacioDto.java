package itch.tpw.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TipoEspacioDto {

	private Long id;
	// La genera el servicio a partir del nombre al crear; la del cuerpo se ignora
	private String clave;
	private String nombre;
	private String descripcion;
	private Integer estatus;
	// Solo de lectura: cuantos espacios activos tienen este tipo
	private Long espacios;
}

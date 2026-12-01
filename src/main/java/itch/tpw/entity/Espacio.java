package itch.tpw.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "espacio")
public class Espacio {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;
	@Column(name = "nombre")
	private String nombre;
	// Solo el nombre del archivo; la imagen vive en la carpeta externa fotos_espacios
	@Column(name = "fotoLugar")
	private String fotoLugar;
	// (30 nov 2026) Antes: @Enumerated(EnumType.STRING) private TipoEspacio tipo;
	// Ahora es la clave de un registro de tipo_espacio (AULA, EXPLANADA...); se valida en el service
	@Column(name = "tipo")
	private String tipo;
	@Column(name = "capacidad")
	private Integer capacidad;
	@Column(name = "esAlAireLibre")
	private Boolean esAlAireLibre;
	@Column(name = "ubicacionFisica")
	private String ubicacionFisica;
	@Enumerated(EnumType.STRING)
	@Column(name = "estado")
	private EstadoEspacio estado;
	// 1 = activo, 0 = inactivo (borrado logico)
	@Column(name = "estatus")
	private Integer estatus;
}

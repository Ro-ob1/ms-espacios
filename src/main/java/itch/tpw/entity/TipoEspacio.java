package itch.tpw.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// (30 nov 2026) Antes el tipo era un enum fijo y no se podia registrar, por ejemplo, una explanada:
// public enum TipoEspacio {
// 	AULA, AUDITORIO, CANCHA, LABORATORIO
// }
// Ahora los tipos viven en la tabla tipo_espacio y el ADMINISTRADOR los crea, edita y da de baja.
// El espacio sigue guardando el tipo como texto (la clave: AULA, EXPLANADA...), asi que ms-eventos,
// la agenda y el front reciben lo mismo que antes.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tipo_espacio")
public class TipoEspacio {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;
	// Lo que se guarda en espacio.tipo: mayusculas, sin acentos y con _ (Area verde -> AREA_VERDE). No cambia al editar
	@Column(name = "clave", unique = true, nullable = false, length = 50)
	private String clave;
	// Como se muestra: Aula, Explanada, Area deportiva...
	@Column(name = "nombre", nullable = false, length = 50)
	private String nombre;
	@Column(name = "descripcion", length = 150)
	private String descripcion;
	// 1 = activo, 0 = inactivo (borrado logico)
	@Column(name = "estatus")
	private Integer estatus;
}

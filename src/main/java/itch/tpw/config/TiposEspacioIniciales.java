package itch.tpw.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import itch.tpw.entity.TipoEspacio;
import itch.tpw.repository.TipoEspacioRepository;
import lombok.AllArgsConstructor;

// (30 nov 2026) Al arrancar, deja la base lista para los tipos de espacio de la tabla tipo_espacio:
// 1. Quita la regla que Hibernate creo cuando el tipo era enum (solo aceptaba AULA, AUDITORIO, CANCHA o
//    LABORATORIO); sin quitarla, la base rechaza un espacio de tipo EXPLANADA.
// 2. Si la tabla esta vacia, registra los 4 tipos de antes, para que los espacios que ya existen sigan validos.
// Las dos cosas solo hacen algo la primera vez; despues no cambian nada.
@Component
@AllArgsConstructor
public class TiposEspacioIniciales implements ApplicationRunner {

	private JdbcTemplate jdbcTemplate;
	private TipoEspacioRepository tipoRepository;

	@Override
	public void run(ApplicationArguments args) {
		jdbcTemplate.execute("ALTER TABLE espacio DROP CONSTRAINT IF EXISTS espacio_tipo_check");

		if (tipoRepository.count() == 0) {
			registrar("AULA", "Aula", "Salón de clases");
			registrar("AUDITORIO", "Auditorio", "Sala para conferencias y presentaciones");
			registrar("CANCHA", "Área deportiva", "Cancha o espacio para deportes");
			registrar("LABORATORIO", "Laboratorio", "Laboratorio o centro de cómputo");
		}
	}

	private void registrar(String clave, String nombre, String descripcion) {
		tipoRepository.save(new TipoEspacio(null, clave, nombre, descripcion, 1));
	}
}

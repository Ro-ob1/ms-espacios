package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tpw.entity.Espacio;

public interface EspacioRepository extends JpaRepository<Espacio, Long> {

	List<Espacio> findByEstatus(Integer estatus);

	Optional<Espacio> findByNombreIgnoreCase(String nombre);

	// Busqueda: el nombre contiene el texto, sin importar mayusculas
	List<Espacio> findByNombreContainingIgnoreCase(String nombre);

	List<Espacio> findByNombreContainingIgnoreCaseAndEstatus(String nombre, Integer estatus);

	// Cuantos espacios usan un tipo (para no dar de baja un tipo que siguen usando espacios activos)
	long countByTipoAndEstatus(String tipo, Integer estatus);
}

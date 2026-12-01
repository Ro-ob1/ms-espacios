package itch.tpw.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import itch.tpw.entity.TipoEspacio;

public interface TipoEspacioRepository extends JpaRepository<TipoEspacio, Long> {

	List<TipoEspacio> findByEstatusOrderByNombreAsc(Integer estatus);

	List<TipoEspacio> findAllByOrderByNombreAsc();

	Optional<TipoEspacio> findByClave(String clave);

	Optional<TipoEspacio> findByNombreIgnoreCase(String nombre);
}

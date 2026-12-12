package cl.elvolcan.repository;

import cl.elvolcan.entity.MovimientoInventario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    List<MovimientoInventario> findTop20ByOrderByFechaDescIdDesc();
}

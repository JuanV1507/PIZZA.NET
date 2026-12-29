package com.Proyecto.Web.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.Proyecto.Web.Model.MovimientoCaja;

@Repository
public interface MovimientoCajaRepository extends JpaRepository<MovimientoCaja, Long> {

    List<MovimientoCaja> findByCajaIdCajaOrderByFechaHoraDesc(Long idCaja);

    boolean existsByFolioReferenciaAndTipo(String folioReferencia, MovimientoCaja.TipoMovimiento tipo);
}

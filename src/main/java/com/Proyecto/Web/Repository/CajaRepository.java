package com.Proyecto.Web.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.Proyecto.Web.Model.Caja;

@Repository
public interface CajaRepository extends JpaRepository<Caja, Long> {

    Optional<Caja> findFirstByPuntoVentaAndEstadoOrderByFechaAperturaDesc(String puntoVenta, Caja.EstadoCaja estado);

    boolean existsByPuntoVentaAndEstado(String puntoVenta, Caja.EstadoCaja estado);

    List<Caja> findAllByOrderByFechaAperturaDesc();
}

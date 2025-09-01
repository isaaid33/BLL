package accesoBLL;

import accesoDAL.ContratoDetalleDAL;
import accesoDAL.ContratoEncabezadoDAL;
import accesoDAL.FlotaDAL;
import accesoDAL.ProductoAdicionalDAL;
import accesoDAL.VehiculoDAL;
import accesoDAL.VehiculoDAL.VehiculoBasico;

import entidades.ContratoAlquiler;
import entidades.DetalleContrato;
import entidades.EEstadoContrato;
import entidades.EEstadoVehiculo;
import entidades.ETipoMovimiento;
import entidades.IProductoAlquilable;
import entidades.MovimientoFlota;
import entidades.Vehiculo;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * BLL de Contratos:
 * - Formalizar: valida cliente, vehículos, stock, forma de pago; cambia estados;
 *   registra movimientos; persiste encabezado y detalle; fecha del contrato = hoy.
 * - Devolución: vehículos a DISPONIBLE, movimiento INGRESO, repone stock de adicionales.
 * - Anulación: simétrica a la devolución + estado ANULADO.
 * Incluye rollback sencillo si falla la formalización.
 */
public class ContratoBLL {

    private final VehiculoDAL vehDAL = new VehiculoDAL();
    private final FlotaDAL flotaDAL = new FlotaDAL();
    private final ProductoAdicionalDAL prodDAL = new ProductoAdicionalDAL();
    private final ContratoEncabezadoDAL encDAL = new ContratoEncabezadoDAL();
    private final ContratoDetalleDAL detDAL = new ContratoDetalleDAL();

    // ================== FORMALIZAR ==================

    public boolean formalizar(ContratoAlquiler ctr){
        if (ctr == null) return false;
        if (ctr.getEstado() != EEstadoContrato.REGISTRADO) return false;
        if (ctr.getCliente() == null || !ctr.getCliente().isActivo()) return false;
        if (ctr.getDetalles().isEmpty()) return false;
        if (ctr.getFormaPago() == null) return false; // Requisito de rúbrica

        // 1) Validar vehículos DISPONIBLES (DAL y memoria)
        for (DetalleContrato d : ctr.getDetalles()) {
            IProductoAlquilable p = d.getItem();
            if (p instanceof Vehiculo v) {
                VehiculoBasico vb = vehDAL.buscarPorPlaca(v.getPlaca());
                if (vb == null) return false;
                if (vb.estado != EEstadoVehiculo.DISPONIBLE
                        || v.getEstado() != EEstadoVehiculo.DISPONIBLE) return false;
            }
        }

        // 2) Validar stock de adicionales y reservar (rebajar)
        if (!reservarStockAdicionales(ctr)) return false;

        try {
            // 3) Fecha de contrato = ahora (al formalizar)
            ctr.setFechaContrato(LocalDate.now());

            // 4) Cambiar estados y registrar movimientos
            for (DetalleContrato d : ctr.getDetalles()) {
                IProductoAlquilable p = d.getItem();
                if (p instanceof Vehiculo v) {
                    v.setEstado(EEstadoVehiculo.EN_CONTRATO);
                    vehDAL.actualizarEstado(v.getPlaca(), EEstadoVehiculo.EN_CONTRATO);
                    flotaDAL.guardarMovimiento(new MovimientoFlota(
                        v.getPlaca(),
                        ETipoMovimiento.EN_CONTRATO,
                        LocalDate.now(),
                        "Contrato " + ctr.getNumero()
                    ));
                }
            }

            // 5) Totales (la Entidad debe aplicar descuentos por cliente,
            //    descuentos especiales por vehículos eléctricos y el IVA)
            ctr.recalcularTotales();

            // 6) Persistir encabezado + detalle y marcar estado FORMALIZADO
            encDAL.guardar(ctr);
            detDAL.guardarLineas(ctr);
            encDAL.actualizarEstado(ctr.getNumero(), EEstadoContrato.FORMALIZADO);

            return true;

        } catch (Exception ex) {
            // Rollback simple: restituir stock y devolver estados de vehículos
            revertirStockAdicionales(ctr);
            for (DetalleContrato d : ctr.getDetalles()) {
                IProductoAlquilable p = d.getItem();
                if (p instanceof Vehiculo v) {
                    vehDAL.actualizarEstado(v.getPlaca(), EEstadoVehiculo.DISPONIBLE);
                }
            }
            return false;
        }
    }

    // ================== DEVOLUCIÓN ==================

    /** Devuelve vehículos a DISPONIBLE, repone stock de adicionales y registra INGRESO. */
    public void registrarDevolucion(ContratoAlquiler ctr){
        if (ctr == null) return;

        // Reponer stock de adicionales
        revertirStockAdicionales(ctr);

        // Devolver vehículos
        for (DetalleContrato d : ctr.getDetalles()) {
            IProductoAlquilable p = d.getItem();
            if (p instanceof Vehiculo v) {
                v.setEstado(EEstadoVehiculo.DISPONIBLE);
                vehDAL.actualizarEstado(v.getPlaca(), EEstadoVehiculo.DISPONIBLE);
                flotaDAL.guardarMovimiento(new MovimientoFlota(
                    v.getPlaca(),
                    ETipoMovimiento.INGRESO,
                    LocalDate.now(),
                    "Devolución " + ctr.getNumero()
                ));
            }
        }
        // Si manejas un estado "FINALIZADO", podrías actualizar el encabezado aquí.
        // encDAL.actualizarEstado(ctr.getNumero(), EEstadoContrato.FINALIZADO);
    }

    // ================== ANULACIÓN ==================

    /** Anula contrato: restituye stock, vehículos a DISPONIBLE, movimiento INGRESO y estado ANULADO. */
    public boolean anular(ContratoAlquiler ctr){
        if (ctr == null) return false;

        // Reponer stock de adicionales
        revertirStockAdicionales(ctr);

        // Devolver vehículos y registrar movimiento de ingreso por anulación
        for (DetalleContrato d : ctr.getDetalles()) {
            IProductoAlquilable p = d.getItem();
            if (p instanceof Vehiculo v) {
                vehDAL.actualizarEstado(v.getPlaca(), EEstadoVehiculo.DISPONIBLE);
                flotaDAL.guardarMovimiento(new MovimientoFlota(
                    v.getPlaca(),
                    ETipoMovimiento.INGRESO,
                    LocalDate.now(),
                    "Anulación " + ctr.getNumero()
                ));
            }
        }
        encDAL.actualizarEstado(ctr.getNumero(), EEstadoContrato.ANULADO);
        return true;
    }

    // ================== STOCK HELPERS ==================

    /** Construye un mapa {codigoAdicional -> cantidad} desde el detalle del contrato. */
    private Map<String,Integer> consumoAdicionales(ContratoAlquiler ctr){
        Map<String,Integer> consumo = new HashMap<>();
        for (DetalleContrato d : ctr.getDetalles()) {
            IProductoAlquilable item = d.getItem();
            if (!(item instanceof Vehiculo)) {
                String cod = item.getIdProductoAlquiler();
                consumo.put(cod, consumo.getOrDefault(cod, 0) + d.getCantidad());
            }
        }
        return consumo;
    }

    /** Valida y rebaja el stock de productos adicionales (reserva). */
    private boolean reservarStockAdicionales(ContratoAlquiler ctr){
        Map<String,Integer> consumo = consumoAdicionales(ctr);
        // Validar
        for (var e : consumo.entrySet()) {
            Integer stock = prodDAL.obtenerStock(e.getKey());
            Boolean activo = prodDAL.estaActivo(e.getKey());
            if (stock == null || activo == null || !activo || stock < e.getValue()) return false;
        }
        // Rebajar
        for (var e : consumo.entrySet()) {
            int nuevo = prodDAL.obtenerStock(e.getKey()) - e.getValue();
            prodDAL.actualizarStock(e.getKey(), Math.max(0, nuevo));
        }
        return true;
    }

    /** Restituye el stock de productos adicionales (para devolución o anulación/rollback). */
    private void revertirStockAdicionales(ContratoAlquiler ctr){
        Map<String,Integer> consumo = consumoAdicionales(ctr);
        for (var e : consumo.entrySet()) {
            Integer stock = prodDAL.obtenerStock(e.getKey());
            if (stock != null) {
                prodDAL.actualizarStock(e.getKey(), stock + e.getValue());
            }
        }
    }
}

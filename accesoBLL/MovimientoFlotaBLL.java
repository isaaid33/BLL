package accesoBLL;

import accesoDAL.FlotaDAL;
import accesoDAL.VehiculoDAL;
import accesoDAL.VehiculoDAL.VehiculoBasico;
import entidades.ETipoMovimiento;
import entidades.EEstadoVehiculo;
import entidades.MovimientoFlota;

import java.time.LocalDate;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * MovimientoFlotaBLL — ajustado a tu ETipoMovimiento real.
 *
 * ETipoMovimiento: INGRESO, EN_CONTRATO, A_TALLER, RETORNA_DE_TALLER, FUERA_DE_FLOTA
 * EEstadoVehiculo: DISPONIBLE, EN_CONTRATO, EN_MANTENIMIENTO, FUERA_DE_FLOTA
 */
public class MovimientoFlotaBLL {

    private final FlotaDAL flotaDAL;
    private final VehiculoDAL vehiculoDAL;

    public MovimientoFlotaBLL() {
        this.flotaDAL = new FlotaDAL();
        this.vehiculoDAL = new VehiculoDAL();
    }

    // ===================== INGRESO =====================
    public MovimientoFlota registrarIngresoVehiculo(String placa, LocalDate fecha, String detalle,
                                                    String marca, String modelo, String color) {
        if (!validar(placa, fecha)) return null;

        vehiculoDAL.guardarOActualizarEstado(placa, nv(marca), nv(modelo), nv(color), EEstadoVehiculo.DISPONIBLE);
        MovimientoFlota mov = new MovimientoFlota(placa.trim().toUpperCase(),
                ETipoMovimiento.INGRESO, fecha, texto(detalle, "Ingreso de vehículo a la flota"));
        flotaDAL.guardarMovimiento(mov);
        return mov;
    }

    // ============== SALIDA POR CONTRATO ===============
    public MovimientoFlota registrarSalidaPorContrato(String placa, LocalDate fecha, String detalle) {
        if (!validar(placa, fecha)) return null;
        VehiculoBasico v = existeVehiculo(placa);
        if (v == null) return null;

        if (v.estado == EEstadoVehiculo.EN_CONTRATO) {
            JOptionPane.showMessageDialog(null, "Ya está EN_CONTRATO: " + placa);
            return null;
        }
        if (v.estado == EEstadoVehiculo.FUERA_DE_FLOTA) {
            JOptionPane.showMessageDialog(null, "Está FUERA_DE_FLOTA: " + placa);
            return null;
        }

        vehiculoDAL.actualizarEstado(placa, EEstadoVehiculo.EN_CONTRATO);
        MovimientoFlota mov = new MovimientoFlota(placa.trim().toUpperCase(),
                ETipoMovimiento.EN_CONTRATO, fecha, texto(detalle, "Salida por contrato"));
        flotaDAL.guardarMovimiento(mov);
        return mov;
    }

    // =================== A MANTENIMIENTO ===================
    public MovimientoFlota pasarAMantenimiento(String placa, LocalDate fecha, String detalle) {
        if (!validar(placa, fecha)) return null;
        VehiculoBasico v = existeVehiculo(placa);
        if (v == null) return null;

        if (v.estado == EEstadoVehiculo.EN_CONTRATO) {
            JOptionPane.showMessageDialog(null, "No se puede: está EN_CONTRATO: " + placa);
            return null;
        }
        if (v.estado == EEstadoVehiculo.FUERA_DE_FLOTA) {
            JOptionPane.showMessageDialog(null, "No se puede: está FUERA_DE_FLOTA: " + placa);
            return null;
        }

        vehiculoDAL.actualizarEstado(placa, EEstadoVehiculo.EN_MANTENIMIENTO);
        MovimientoFlota mov = new MovimientoFlota(placa.trim().toUpperCase(),
                ETipoMovimiento.A_TALLER, fecha, texto(detalle, "Traslado a mantenimiento"));
        flotaDAL.guardarMovimiento(mov);
        return mov;
    }

    // =================== DE MANTENIMIENTO ===================
    public MovimientoFlota regresarDeMantenimiento(String placa, LocalDate fecha, String detalle) {
        if (!validar(placa, fecha)) return null;
        VehiculoBasico v = existeVehiculo(placa);
        if (v == null) return null;

        if (v.estado != EEstadoVehiculo.EN_MANTENIMIENTO) {
            JOptionPane.showMessageDialog(null, "No está en mantenimiento: " + v.estado);
            return null;
        }

        vehiculoDAL.actualizarEstado(placa, EEstadoVehiculo.DISPONIBLE);
        MovimientoFlota mov = new MovimientoFlota(placa.trim().toUpperCase(),
                ETipoMovimiento.RETORNA_DE_TALLER, fecha, texto(detalle, "Regresa de mantenimiento"));
        flotaDAL.guardarMovimiento(mov);
        return mov;
    }

    // =================== FUERA DE FLOTA ===================
    public MovimientoFlota marcarFueraDeFlota(String placa, LocalDate fecha, String detalle,
                                              Integer anioFabricacion, int anioActual, int kilometraje) {
        if (!validar(placa, fecha)) return null;
        if (anioActual <= 0 || kilometraje < 0) {
            JOptionPane.showMessageDialog(null, "Datos inválidos de año o kilometraje.");
            return null;
        }

        VehiculoBasico v = existeVehiculo(placa);
        if (v == null) return null;

        if (v.estado == EEstadoVehiculo.EN_CONTRATO) {
            JOptionPane.showMessageDialog(null, "No se puede: está EN_CONTRATO: " + placa);
            return null;
        }

        boolean porEdad = false;
        if (anioFabricacion != null && anioFabricacion > 0) {
            int edad = Math.max(0, anioActual - anioFabricacion);
            porEdad = edad >= 4;
        }
        boolean porKm = kilometraje >= 90000;
        if (!porEdad && !porKm) {
            JOptionPane.showMessageDialog(null, "No cumple criterio (edad<4 y km<90000)");
            return null;
        }

        vehiculoDAL.actualizarEstado(placa, EEstadoVehiculo.FUERA_DE_FLOTA);
        String causa = porEdad && porKm ? "Por edad y km" : (porEdad ? "Por edad (≥4 años)" : "Por km (≥90 000)");
        MovimientoFlota mov = new MovimientoFlota(placa.trim().toUpperCase(),
                ETipoMovimiento.FUERA_DE_FLOTA, fecha, texto(detalle, causa));
        flotaDAL.guardarMovimiento(mov);
        return mov;
    }

    // =================== CONSULTA ===================
    public List<MovimientoFlota> getHistorialMovimientos(String placa) {
        if (placa == null || placa.isBlank()) {
            JOptionPane.showMessageDialog(null, "Placa obligatoria.");
            return null;
        }
        return flotaDAL.listarPorPlaca(placa.trim().toUpperCase());
    }

    // =============== HELPERS ===============
    private VehiculoBasico existeVehiculo(String placa) {
        VehiculoBasico v = vehiculoDAL.buscarPorPlaca(placa.trim().toUpperCase());
        if (v == null) {
            JOptionPane.showMessageDialog(null, "No existe vehículo: " + placa);
        }
        return v;
    }

    private boolean validar(String placa, LocalDate fecha) {
        if (placa == null || placa.isBlank()) {
            JOptionPane.showMessageDialog(null, "Placa obligatoria.");
            return false;
        }
        if (fecha == null) {
            JOptionPane.showMessageDialog(null, "Fecha obligatoria.");
            return false;
        }
        return true;
    }

    private String nv(String s) { return (s == null ? "" : s.trim()); }
    private String texto(String s, String def) { return (s == null || s.isBlank()) ? def : s.trim(); }
}

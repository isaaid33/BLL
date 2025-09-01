package accesoBLL;

import accesoDAL.VehiculoDAL;
import accesoDAL.VehiculoDAL.VehiculoBasico;
import entidades.EEstadoVehiculo;

public class VehiculoBLL {

    private final VehiculoDAL dal;

    public VehiculoBLL() {
        this.dal = new VehiculoDAL();
    }

    // Registrar (5 columnas en el .dat)
    public void registrarVehiculo(String placa, String marca, String modelo, String color, EEstadoVehiculo estado) {
        if (placa == null || placa.trim().isEmpty()) return;

        String p  = placa.trim().toUpperCase();
        // evita duplicado
        if (dal.buscarPorPlaca(p) != null) return;

        String m  = (marca  == null ? "" : marca.trim());
        String mo = (modelo == null ? "" : modelo.trim());
        String c  = (color  == null ? "" : color.trim());
        EEstadoVehiculo e = (estado == null ? EEstadoVehiculo.DISPONIBLE : estado);

        dal.guardarVehiculo(p, m, mo, c, e);
    }

    public VehiculoBasico buscarVehiculo(String placa) {
        if (placa == null) return null;
        return dal.buscarPorPlaca(placa.trim().toUpperCase());
    }

    public void actualizarEstado(String placa, EEstadoVehiculo nuevoEstado) {
        if (placa == null || nuevoEstado == null) return;
        dal.actualizarEstado(placa.trim().toUpperCase(), nuevoEstado);
    }

    // “Borrado lógico”: fuera de flota
    public void borrarVehiculo(String placa) {
        actualizarEstado(placa, EEstadoVehiculo.FUERA_DE_FLOTA);
    }
}

package accesoBLL;

import accesoDAL.ProductoAdicionalDAL;

public class ProductoAdicionalBLL {

    private final ProductoAdicionalDAL dal = new ProductoAdicionalDAL();

    public void registrar(String codigo, String descripcion, double tarifaDia, int stock, boolean activo) {
        dal.guardar(codigo, descripcion, tarifaDia, stock, activo);
    }

    public Integer obtenerStock(String codigo) {
        return dal.obtenerStock(codigo);
    }

    public Boolean estaActivo(String codigo) {
        return dal.estaActivo(codigo);
    }

    public void actualizarStock(String codigo, int nuevoStock) {
        dal.actualizarStock(codigo, nuevoStock);
    }
}

package accesoBLL;

import accesoDAL.ClienteDAL;
import accesoDAL.ClienteDAL.ClienteBasico;
import entidades.Cliente;

/**
 * Capa de negocio (BLL) para CLIENTE. Envuelve a ClienteDAL y aplica reglas
 * simples: - Normaliza entradas. - Define "borrado" como borrado lógico (activo
 * = N). - Expone los 4 métodos que pide la rúbrica: Registrar, Buscar,
 * Actualizar, Borrar.
 */
public class ClienteBLL {

    private final ClienteDAL dal;

    public ClienteBLL() {
        this.dal = new ClienteDAL();
    }

    /**
     * RegistrarCliente: Recibe la entidad Cliente (del modelo) y delega en el
     * DAL. El DAL ya sabe convertir Cliente -> ClienteBasico (DTO) y guardarlo.
     */
    public void registrarCliente(Cliente cliente) {
        if (cliente == null) {
            return;
        }
        dal.guardarCliente(cliente);
    }

    /**
     * BuscarCliente: Devuelve un DTO simple (ClienteBasico) para mostrar en UI
     * sin reconstruir subclases.
     */
    public ClienteBasico buscarCliente(String identificacion) {
        if (identificacion == null) {
            return null;
        }
        return dal.buscarPorIdentificacion(identificacion.trim());
    }

    /**
     * ActualizarCliente: En este prototipo el “update” que soportamos es el
     * cambio de ACTIVO (S/N). Si más adelante agregas “actualizar nombre/tipo”,
     * se implementa en el DAL con un modificarLinea(...) y aquí lo encapsulas.
     */
    public void actualizarClienteActivo(String identificacion, boolean nuevoActivo) {
        if (identificacion == null || identificacion.trim().isEmpty()) {
            return;
        }
        dal.actualizarActivo(identificacion.trim(), nuevoActivo);
    }

    /**
     * BorrarCliente: Borrado LÓGICO -> pone activo = false (N). Con archivos
     * secuenciales es una estrategia usual y suficiente para la rúbrica.
     */
    public void borrarCliente(String identificacion) {
        actualizarClienteActivo(identificacion, false);
    }
}

package accesoBLL;

import accesoDAL.UsuarioDAL;

/**
 * Fachada de seguridad: - Autenticar (retorna el Perfil si credenciales
 * válidas; null si no). - Crear usuarios (solo desde una pantalla de admin). -
 * Verificar permisos por perfil para habilitar menús/acciones.
 *
 * Nota: el hash/validación de contraseña se realiza en UsuarioDAL.
 */
public class UsuarioBLL {

    private final UsuarioDAL usuarioDAL;

    public UsuarioBLL(UsuarioDAL usuarioDAL) {
        this.usuarioDAL = usuarioDAL;
    }

    /**
     * Autentica y retorna el perfil del usuario; null si falla.
     */
    public UsuarioDAL.PerfilUsuario autenticar(String usuario, String passwordPlano) {
        boolean ok = usuarioDAL.validarLogin(usuario, passwordPlano);
        if (!ok) {
            return null;
        }
        var reg = usuarioDAL.buscar(usuario);
        return (reg != null) ? reg.perfil : null;
    }

    /**
     * Alta de usuario con perfil. Lanza IllegalStateException si ya existe.
     */
    public void crearUsuario(String usuario, String passwordPlano, UsuarioDAL.PerfilUsuario perfil) {
        usuarioDAL.registrar(usuario, passwordPlano, perfil);
    }

    /**
     * Obtiene el perfil del usuario (o null si no existe).
     */
    public UsuarioDAL.PerfilUsuario getPerfil(String usuario) {
        var reg = usuarioDAL.buscar(usuario);
        return (reg != null) ? reg.perfil : null;
    }

    /**
     * Verifica permiso para una opción del sistema. Ajusta nombres a tu UI.
     */
    public boolean tienePermiso(UsuarioDAL.PerfilUsuario perfil, String opcionMenu) {
        if (perfil == null || opcionMenu == null) {
            return false;
        }
        String op = opcionMenu.trim().toUpperCase();

        switch (perfil) {
            case ADMIN:
                return true; // acceso total
            case MANTENIMIENTOS:
                return op.startsWith("CLIENTE_")
                        || op.startsWith("VEHICULO_")
                        || op.startsWith("PRODUCTO_")
                        || op.equals("CONSULTA_MOV_PLACA");
            case PROCESOS:
                return op.equals("CONTRATO_FORMALIZAR")
                        || op.equals("CONTRATO_ANULAR")
                        || op.equals("CONSULTA_MOV_PLACA")
                        || op.equals("PASAR_A_TALLER")
                        || op.equals("RETORNAR_DE_TALLER");
            case CONSULTAS:
                return op.startsWith("CONSULTA_");
            default:
                return false;
        }
    }
}

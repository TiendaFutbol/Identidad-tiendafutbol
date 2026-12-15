package cl.tienda.ms.identidad.dto;

import cl.tienda.ms.identidad.model.Rol;
import cl.tienda.ms.identidad.model.Usuario;
import java.time.LocalDate;

public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String apellido,
        String correo,
        LocalDate fechaNacimiento,
        Rol rol,
        Long comunaId,
        String direccion,
        boolean tieneClave,
        boolean googleVinculado) {

    public static UsuarioResponse from(Usuario usuario) {
        String clave = usuario.getClave();
        boolean tieneClave = clave != null && !clave.isBlank()
                && !clave.startsWith("REEMPLAZAR_");
        return new UsuarioResponse(
                usuario.getId(), usuario.getRun(), usuario.getNombre(), usuario.getApellido(),
                usuario.getCorreo(), usuario.getFechaNacimiento(), usuario.getRol(),
                usuario.getComunaId(), usuario.getDireccion(), tieneClave,
                usuario.getGoogleSub() != null);
    }
}

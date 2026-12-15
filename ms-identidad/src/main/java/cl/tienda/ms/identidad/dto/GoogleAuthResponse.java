package cl.tienda.ms.identidad.dto;

public record GoogleAuthResponse(boolean requiereRegistro, AuthResponse auth,
        String correo, String nombre, String apellido) {}

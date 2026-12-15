package cl.tienda.ms.identidad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record GoogleRegistroRequest(
        @NotBlank @Size(max = 10000) String credential,
        @NotBlank @Size(max = 20) String run,
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Size(max = 100) String apellido,
        @Past LocalDate fechaNacimiento,
        @Positive Long comunaId,
        @Size(max = 200) String direccion) {}

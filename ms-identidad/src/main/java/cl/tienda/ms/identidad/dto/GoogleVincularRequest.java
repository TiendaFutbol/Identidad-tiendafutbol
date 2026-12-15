package cl.tienda.ms.identidad.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GoogleVincularRequest(
        @NotBlank @Size(max = 10000) String credential,
        @NotBlank @Size(max = 72) String claveActual) {}

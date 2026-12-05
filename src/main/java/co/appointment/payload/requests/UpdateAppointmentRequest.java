package co.appointment.payload.requests;

import co.appointment.shared.customAnnotations.ValidUuid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class UpdateAppointmentRequest extends NewAppointmentRequest {

    @NotNull(message = "Appointment Id cannot be null")
    @ValidUuid(message = "Invalid UUID format for id")
    private String id;

    @NotNull
    @NotEmpty
    @NotBlank
    private String status;
}

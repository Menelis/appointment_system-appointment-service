package co.appointment.payload.requests;

import co.appointment.shared.customAnnotations.ValidUuid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAppointmentStatusRequest {
    @ValidUuid(message = "Invalid UUID format for id")
    private String id;

    @NotNull
    @NotEmpty
    @NotBlank
    private String status;

    @NotNull
    @NotEmpty
    @NotBlank
    private String reason;
}

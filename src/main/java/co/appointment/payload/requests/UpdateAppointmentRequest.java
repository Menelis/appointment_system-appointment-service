package co.appointment.payload.requests;

import co.appointment.shared.customAnnotations.ValidEnum;
import co.appointment.shared.customAnnotations.ValidUuid;
import co.appointment.shared.enums.AppointmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class UpdateAppointmentRequest extends NewAppointmentRequest {

    @NotBlank
    @ValidUuid(message = "Invalid UUID format for id")
    private String id;

    @NotNull(message = "Status is required and must be one of: CONFIRMED, CANCELLED, PENDING_CONFIRMATION")
    @ValidEnum(
            enumClass = AppointmentStatus.class,
            message = "Status must be one of: CONFIRMED, CANCELLED, PENDING_CONFIRMATION")
    private String status;

    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    private String reason;
}

package co.appointment.payload.requests;

import co.appointment.shared.customAnnotations.ValidUuid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Data;

@Data
public class NewAppointmentRequest {

    @ValidUuid(message = "Invalid UUID format for Branch Id")
    @NotBlank
    private String branchId;

    @NotNull(message = "Appointment Date cannot be empty")
    @Future(message = "Appointment Date must be in the future")
    private LocalDate appointmentDate;

    @ValidUuid(message = "Invalid UUID format for slot Id")
    @NotBlank
    private String slotId;

    @Size(max = 500, message = "Only 500 characters are allowed for appointment description")
    private String description;
}

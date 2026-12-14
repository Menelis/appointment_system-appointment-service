package co.appointment.service;

import static co.appointment.shared.constant.EventTypeConstants.BOOKING_CANCELLED_EVENT;
import static co.appointment.shared.constant.EventTypeConstants.BOOKING_CONFIRMED_EVENT;
import static co.appointment.shared.constant.EventTypeConstants.BOOKING_PENDING_CONFIRMATION_EVENT;
import static co.appointment.shared.enums.AppointmentStatus.CANCELLED;
import static co.appointment.shared.enums.AppointmentStatus.PENDING_CONFIRMATION;

import co.appointment.cache.CacheStore;
import co.appointment.config.AppConfigProperties;
import co.appointment.dto.AppointmentDTO;
import co.appointment.kafka.KafkaProducerService;
import co.appointment.mapper.AppointmentMapper;
import co.appointment.payload.requests.NewAppointmentRequest;
import co.appointment.payload.requests.UpdateAppointmentRequest;
import co.appointment.payload.requests.UpdateAppointmentStatusRequest;
import co.appointment.persistence.AppointmentEntity;
import co.appointment.persistence.AppointmentRepository;
import co.appointment.persistence.SlotEntity;
import co.appointment.shared.constant.RoleConstants;
import co.appointment.shared.constant.TokenConstants;
import co.appointment.shared.dto.ServiceResponseDto;
import co.appointment.shared.enums.AppointmentStatus;
import co.appointment.shared.event.AppointmentEvent;
import co.appointment.shared.event.DomainEventMessage;
import co.appointment.shared.exception.ServiceException;
import co.appointment.shared.record.BranchSummary;
import co.appointment.shared.security.AuthenticationFacade;
import co.appointment.shared.util.SharedObjectUtils;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentMapper appointmentMapper;
    private final AuthenticationFacade authenticationFacade;
    private final AppConfigProperties configProperties;
    private final KafkaProducerService kafkaProducerService;

    // Cache store to check if lookup ids exists
    private final CacheStore cacheStore;

    private static final Set<String> APPOINTMENT_MANAGEMENT_ROLES =
            Set.of(RoleConstants.ADMIN_ROLE, RoleConstants.TELLER_ROLE);

    public Page<AppointmentDTO> getAllAppointments(
            final int pageNo, final int pageSize, final String referenceNo, final UUID xCorrelationId) {

        Pageable pageable = SharedObjectUtils.getPageable(pageNo, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        final Page<AppointmentEntity> appointments = fetchAppointments(referenceNo, pageable);

        return appointments.map(appointmentMapper::toDTO);
    }

    private Page<AppointmentEntity> fetchAppointments(final String referenceNo, final Pageable pageable) {
        boolean isAdmin = authenticationFacade.hasRole(RoleConstants.ADMIN_ROLE);
        boolean isTeller = authenticationFacade.hasRole(RoleConstants.TELLER_ROLE);
        boolean hasRef = StringUtils.hasText(referenceNo);

        if (isAdmin || isTeller) {
            return hasRef
                    ? appointmentRepository.findAllByReferenceNo(referenceNo, pageable)
                    : appointmentRepository.findAll(pageable);
        }
        UUID userId = authenticationFacade.getUserId();
        return hasRef
                ? appointmentRepository.findAllByCustomerIdAndReferenceNo(userId, referenceNo, pageable)
                : appointmentRepository.findAllByCustomerId(userId, pageable);
    }

    public Optional<AppointmentDTO> getAppointmentById(final UUID id, final UUID xCorrelationId) {
        Optional<AppointmentEntity> optionalAppointment = appointmentRepository.findById(id);
        if (optionalAppointment.isEmpty()) {
            throw new ServiceException(HttpStatus.NO_CONTENT);
        }
        return Optional.of(appointmentMapper.toDTO(optionalAppointment.get()));
    }

    public Optional<ServiceResponseDto> createAppointment(
            final NewAppointmentRequest request, final UUID xCorrelationId) {

        validateBranchId(UUID.fromString(request.getBranchId()));
        validateSlotId(request.getSlotId());

        boolean activeCustomerAppointmentExists = activeCustomerAppointmentExists(request);
        if (activeCustomerAppointmentExists) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    ServiceResponseDto.builder()
                            .success(false)
                            .correlationId(xCorrelationId)
                            .responseMessage(
                                    "There is an already active appointment for date=[%s]. Only one booking can be made on the date."
                                            .formatted(request.getAppointmentDate()))
                            .build());
        }
        final String referenceNo = UUID.randomUUID().toString();
        AppointmentEntity appointment = appointmentMapper.mapToEntity(request);
        appointment.setStatus(PENDING_CONFIRMATION);
        appointment.setCustomerId(authenticationFacade.getUserId());
        appointment.setReferenceNo(referenceNo);

        appointmentRepository.save(appointment);

        // Publish event for pending confirmation booking
        publishEvent(
                getDomainEventMessage(
                        AppointmentEvent.builder()
                                .referenceNo(referenceNo)
                                .eventId(UUID.randomUUID())
                                .build(),
                        xCorrelationId,
                        PENDING_CONFIRMATION),
                Map.of());
        return Optional.of(ServiceResponseDto.builder()
                .success(true)
                .correlationId(xCorrelationId)
                .referenceNo(referenceNo)
                .responseMessage(
                        "Appointment has been created successfully.Your reference number is: %s".formatted(referenceNo))
                .build());
    }

    public Optional<ServiceResponseDto> updateAppointment(
            final UpdateAppointmentRequest request, final UUID xCorrelationId) {

        AppointmentEntity appointment = appointmentRepository
                .findById(UUID.fromString(request.getId()))
                .orElseThrow(() -> new ServiceException(HttpStatus.NO_CONTENT));

        allowedToPerformAction(isOwner(appointment.getCustomerId()));
        validateStatus(request.getStatus());
        validateReason(request.getStatus(), request.getReason());

        boolean statusChanged = appointmentStatusChanged(appointment.getStatus(), request.getStatus());

        AppointmentStatus status = getStatus(request.getStatus(), appointment.getStatus());
        appointmentMapper.mapToEntity(request, appointment);

        appointment.setUpdatedBy(authenticationFacade.getUserId());
        appointment.setStatus(status);
        appointmentRepository.save(appointment);

        if (statusChanged) {
            publishEvent(
                    getDomainEventMessage(
                            AppointmentEvent.builder()
                                    .referenceNo(appointment.getReferenceNo())
                                    .eventId(UUID.randomUUID())
                                    .build(),
                            xCorrelationId,
                            status),
                    Map.of());
        }
        return Optional.of(ServiceResponseDto.builder()
                .success(true)
                .correlationId(xCorrelationId)
                .build());
    }

    public Optional<ServiceResponseDto> updateAppointmentStatus(
            final UpdateAppointmentStatusRequest request, final UUID xCorrelationId) {

        AppointmentEntity appointment = appointmentRepository
                .findById(UUID.fromString(request.getId()))
                .orElseThrow(() -> new ServiceException(HttpStatus.NO_CONTENT));

        allowedToPerformAction(Objects.equals(appointment.getCustomerId(), authenticationFacade.getUserId()));
        validateStatus(request.getStatus());
        validateReason(request.getStatus(), request.getReason());

        boolean statusChanged = appointmentStatusChanged(appointment.getStatus(), request.getStatus());
        AppointmentStatus status = AppointmentStatus.valueOf(request.getStatus());
        appointment.setUpdatedBy(authenticationFacade.getUserId());
        appointment.setStatus(status);
        appointment.setCancellationReason(request.getReason());
        appointmentRepository.save(appointment);

        if (statusChanged) {
            publishEvent(
                    getDomainEventMessage(
                            AppointmentEvent.builder()
                                    .referenceNo(appointment.getReferenceNo())
                                    .eventId(UUID.randomUUID())
                                    .build(),
                            xCorrelationId,
                            status),
                    Map.of());
        }
        return Optional.of(ServiceResponseDto.builder()
                .success(true)
                .correlationId(xCorrelationId)
                .build());
    }

    public boolean activeCustomerAppointmentExists(final NewAppointmentRequest newAppointmentRequest) {
        return appointmentRepository.activeCustomerAppointmentExists(
                authenticationFacade.getUserId(), newAppointmentRequest.getAppointmentDate(), CANCELLED.name());
    }

    private AppointmentStatus getStatus(final String requestStatus, final AppointmentStatus dbObjectStatus) {
        if (requestStatus != null) {
            return AppointmentStatus.valueOf(requestStatus);
        }
        return dbObjectStatus;
    }

    private boolean appointmentStatusChanged(final AppointmentStatus oldStatus, final String newStatus) {
        return oldStatus != AppointmentStatus.valueOf(newStatus);
    }

    private boolean isOwner(final UUID userId) {

        UUID loggedInUserId = authenticationFacade.getUserId();

        return Objects.equals(loggedInUserId, userId);
    }

    private void allowedToPerformAction(final boolean isOwner) {
        if (isOwner) {
            return;
        }
        List<String> loggedInUserRoles = authenticationFacade.getClaimAsList(TokenConstants.ROLES);
        if (log.isTraceEnabled()) {
            log.trace("Current user roles=[{}]", loggedInUserRoles);
        }
        boolean hasRequiredRole = loggedInUserRoles.stream().anyMatch(APPOINTMENT_MANAGEMENT_ROLES::contains);
        if (!hasRequiredRole) {
            throw new ServiceException(HttpStatus.FORBIDDEN);
        }
    }

    void publishEvent(
            final DomainEventMessage<AppointmentEvent> domainEventMessage, final Map<String, Object> headers) {
        kafkaProducerService.publish(
                configProperties.getKafka().getTopic().getOutgoing().getNotification(), domainEventMessage, headers);
    }

    private DomainEventMessage<AppointmentEvent> getDomainEventMessage(
            final AppointmentEvent appointmentEvent, final UUID xCorrelationId, final AppointmentStatus status) {
        final String eventType = switch (status) {
            case PENDING_CONFIRMATION -> BOOKING_PENDING_CONFIRMATION_EVENT;
            case CONFIRMED -> BOOKING_CONFIRMED_EVENT;
            default -> BOOKING_CANCELLED_EVENT;
        };
        return DomainEventMessage.<AppointmentEvent>builder()
                .event(appointmentEvent)
                .correlationId(xCorrelationId.toString())
                .eventType(eventType)
                .build();
    }

    void validateReason(final String status, final String reason) {
        if (AppointmentStatus.valueOf(status) == CANCELLED && !StringUtils.hasText(reason)) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    ServiceResponseDto.builder()
                            .success(false)
                            .responseMessage("Reason is required when cancelling an appointment.")
                            .build());
        }
    }

    void validateStatus(final String status) {
        if (AppointmentStatus.valueOf(status) == AppointmentStatus.CONFIRMED
                && !authenticationFacade.hasRole(RoleConstants.ADMIN_ROLE)
                && !authenticationFacade.hasRole(RoleConstants.TELLER_ROLE)) {
            throw new ServiceException(
                    HttpStatus.FORBIDDEN,
                    ServiceResponseDto.builder()
                            .success(false)
                            .responseMessage("Only %s or %s roles can set status to CONFIRMED"
                                    .formatted(RoleConstants.ADMIN_ROLE, RoleConstants.TELLER_ROLE))
                            .build());
        }
    }

    void validateSlotId(final String slotId) {
        if (!StringUtils.hasText(slotId)) {
            return;
        }
        SlotEntity slotEntity = cacheStore.getSlotById(UUID.fromString(slotId));
        if (slotEntity == null) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    ServiceResponseDto.builder()
                            .success(false)
                            .responseMessage("Slot Id=[%s] does not belong to existing slots.".formatted(slotId))
                            .build());
        }
    }

    void validateBranchId(final UUID branchId) {
        BranchSummary branchSummary = cacheStore.getBranchById(branchId);
        if (log.isTraceEnabled()) {
            log.trace("branchSummary=[{}]", branchSummary);
        }
        if (branchSummary == null) {
            throw new ServiceException(
                    HttpStatus.BAD_REQUEST,
                    ServiceResponseDto.builder()
                            .success(false)
                            .responseMessage("Branch Id=[%s] does not belong to existing branches.".formatted(branchId))
                            .build());
        }
    }
}

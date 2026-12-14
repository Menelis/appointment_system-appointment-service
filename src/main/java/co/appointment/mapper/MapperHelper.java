package co.appointment.mapper;

import static co.appointment.shared.util.SharedObjectUtils.mapFromKeyCloakUserInfo;

import co.appointment.cache.CacheStore;
import co.appointment.dto.SlotDTO;
import co.appointment.persistence.SlotEntity;
import co.appointment.service.KeycloakAdminService;
import co.appointment.shared.record.BranchSummary;
import co.appointment.shared.record.KeycloakUserSummary;
import co.appointment.shared.record.UserSummary;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MapperHelper {

    private final CacheStore cacheStore;
    private final KeycloakAdminService keycloakAdminService;

    @Named("mapSlot")
    public SlotDTO mapSlot(final UUID id) {
        if (id == null) {
            return null;
        }
        SlotEntity slot = cacheStore.getSlotById(id);
        if (slot == null) {
            return null;
        }

        return SlotDTO.builder()
                .id(slot.getId())
                .slotStart(slot.getSlotStart())
                .slotEnd(slot.getSlotEnd())
                .build();
    }

    @Named("mapBranchSummary")
    public BranchSummary mapBranchSummary(final UUID id) {
        if (id == null) {
            return null;
        }

        return cacheStore.getBranchById(id);
    }

    @Named("mapUserSummary")
    public UserSummary mapUserSummary(final UUID id) {
        if (id == null) {
            return null;
        }
        KeycloakUserSummary keycloakUserSummary = keycloakAdminService.getUserInfo(id.toString());
        if (keycloakUserSummary == null) {
            return null;
        }

        return mapFromKeyCloakUserInfo(keycloakUserSummary);
    }
}

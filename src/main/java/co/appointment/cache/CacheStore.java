package co.appointment.cache;

import co.appointment.persistence.SlotEntity;
import co.appointment.persistence.SlotRepository;
import co.appointment.service.grpc.client.GrpcBranchService;
import co.appointment.shared.record.BranchSummary;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CacheStore {

    private final SlotRepository slotRepository;
    private final GrpcBranchService grpcBranchService;

    @Cacheable(cacheNames = "slots", key = "#id", unless = "#result == null")
    public SlotEntity getSlotById(final UUID id) {
        return slotRepository.findById(id).orElse(null);
    }

    @Cacheable(cacheNames = "branches", key = "#id", unless = "#result == null")
    public BranchSummary getBranchById(final UUID id) {
        return grpcBranchService.getBranchById(id);
    }

    @CacheEvict(
            cacheNames = {"slots", "branches"},
            allEntries = true)
    public void evictAll() {
        // Clears cached maps when reference data is updated
    }
}

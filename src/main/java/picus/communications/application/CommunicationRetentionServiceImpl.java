package picus.communications.application;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.api.CommunicationRetentionService;

@Service
public class CommunicationRetentionServiceImpl implements CommunicationRetentionService {

    private final EntityManager entityManager;

    public CommunicationRetentionServiceImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public int purgeOlderThan(Instant cutoff) {
        List<?> rows = entityManager.createNativeQuery(
                        "select id from communications where created_at < :cutoff")
                .setParameter("cutoff", cutoff)
                .getResultList();
        List<UUID> ids = rows.stream().map(this::toUuid).toList();
        if (ids.isEmpty()) {
            return 0;
        }
        deleteNative("delete from communication_recipients where communication_id in (:ids)", ids);
        deleteNative("delete from communication_attachments where communication_id in (:ids)", ids);
        deleteNative("delete from communication_target_organizations where communication_id in (:ids)", ids);
        deleteNative("delete from communication_target_operators where communication_id in (:ids)", ids);
        deleteNative("delete from communications where id in (:ids)", ids);
        return ids.size();
    }

    private void deleteNative(String sql, List<UUID> ids) {
        entityManager.createNativeQuery(sql).setParameter("ids", ids).executeUpdate();
    }

    private UUID toUuid(Object value) {
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof byte[] bytes && bytes.length == 16) {
            long most = 0;
            long least = 0;
            for (int i = 0; i < 8; i++) {
                most = (most << 8) | (bytes[i] & 0xffL);
                least = (least << 8) | (bytes[i + 8] & 0xffL);
            }
            return new UUID(most, least);
        }
        return UUID.fromString(value.toString());
    }
}

package picus.requests.infrastructure;

import static org.assertj.core.api.Assertions.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import picus.requests.domain.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:outcome-seen-concurrency")
class OutcomeSeenConcurrencyTests {
    @Autowired EntityManagerFactory factory;

    @Test void concurrentSeenUpdatesDoNotEraseAnotherUsersStateAndCanBeRetried() {
        UUID requestId, userA=UUID.randomUUID(), userB=UUID.randomUUID();
        try(EntityManager em=factory.createEntityManager()) {
            em.getTransaction().begin();
            var request=new ServiceRequest(UUID.randomUUID(),UUID.randomUUID(),RecipientType.SINGOLO,"Demo");
            request.takeCharge(); request.reject("Nessuna soluzione"); em.persist(request);
            requestId=request.getId(); em.persist(OutcomeNotification.forRequest(request));
            em.getTransaction().commit();
        }
        try(EntityManager first=factory.createEntityManager(); EntityManager second=factory.createEntityManager()) {
            first.getTransaction().begin(); second.getTransaction().begin();
            try {
                var one=first.find(OutcomeNotification.class,requestId);
                var two=second.find(OutcomeNotification.class,requestId);
                one.isUnseenBy(userA); two.isUnseenBy(userB);
                one.markSeenBy(userA); two.markSeenBy(userB);
                first.getTransaction().commit();
                assertThatThrownBy(second::flush).isInstanceOf(OptimisticLockException.class);
                second.getTransaction().rollback();
            } finally {
                if(first.getTransaction().isActive()) { first.getTransaction().rollback(); }
                if(second.getTransaction().isActive()) { second.getTransaction().rollback(); }
            }
        }
        try(EntityManager em=factory.createEntityManager()) {
            em.getTransaction().begin();
            var stored=em.find(OutcomeNotification.class,requestId);
            assertThat(stored.isUnseenBy(userA)).isFalse();
            assertThat(stored.isUnseenBy(userB)).isTrue();
            stored.markSeenBy(userB); em.getTransaction().commit();
        }
        try(EntityManager em=factory.createEntityManager()) {
            var stored=em.find(OutcomeNotification.class,requestId);
            assertThat(stored.isUnseenBy(userA)).isFalse();
            assertThat(stored.isUnseenBy(userB)).isFalse();
        }
    }
}

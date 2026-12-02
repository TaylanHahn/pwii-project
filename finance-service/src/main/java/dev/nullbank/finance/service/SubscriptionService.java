package dev.nullbank.finance.service;

import dev.nullbank.finance.domain.Plan;
import dev.nullbank.finance.domain.Subscription;
import dev.nullbank.finance.domain.User;
import dev.nullbank.finance.repository.PlanRepository;
import dev.nullbank.finance.repository.SubscriptionRepository;
import dev.nullbank.finance.repository.UserRepository;
import dev.nullbank.finance.resource.ApiException;
import dev.nullbank.finance.resource.dto.FinanceDtos.SubscriptionRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.SubscriptionResponse;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.time.LocalDateTime;

@ApplicationScoped
public class SubscriptionService {

    private static final Logger LOG = Logger.getLogger(SubscriptionService.class);

    @Inject
    SubscriptionRepository subscriptionRepository;

    @Inject
    PlanRepository planRepository;

    @Inject
    UserRepository userRepository;

    @Inject
    MeterRegistry meterRegistry;

    public SubscriptionResponse getMySubscription(Long userId) {
        Subscription sub = subscriptionRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(404, "Assinatura não encontrada para o usuário."));
        return toResponse(sub);
    }

    /* Faz a troca de plano (FREE ou PRO) na assinatura do usuário. Como o analytics-service consulta o /subscriptions/me em tempo real, o acesso aos relatórios já muda na hora */
    @Transactional
    public SubscriptionResponse changeSubscription(Long userId, SubscriptionRequest request) {
        Plan plan = planRepository.findByCode(request.planCode().trim())
                .orElseThrow(() -> new ApiException(404, "Plano não encontrado. Opções válidas: FREE ou PRO."));

        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(404, "Usuário não encontrado."));

        Subscription sub = subscriptionRepository.findByUserId(userId)
                .orElseGet(() -> new Subscription(user, plan));

        sub.setPlan(plan);
        sub.setStatus("ACTIVE");
        sub.setUpdatedAt(LocalDateTime.now());
        subscriptionRepository.persist(sub);

        meterRegistry.counter("nullbank.finance.subscriptions.changed", "plan", plan.getCode()).increment();
        LOG.infof("Assinatura do userId=%d atualizada para o plano %s", userId, plan.getCode());

        return toResponse(sub);
    }

    private SubscriptionResponse toResponse(Subscription sub) {
        Plan plan = sub.getPlan();
        return new SubscriptionResponse(
                sub.getId(),
                sub.getUser().getId(),
                plan.getCode(),
                plan.getName(),
                plan.getMonthlyPrice(),
                plan.isAllowsAnalytics(),
                sub.getStatus(),
                sub.getUpdatedAt()
        );
    }
}
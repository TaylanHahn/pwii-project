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
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock
    SubscriptionRepository subscriptionRepository;

    @Mock
    PlanRepository planRepository;

    @Mock
    UserRepository userRepository;

    SimpleMeterRegistry meterRegistry;
    SubscriptionService subscriptionService;

    @BeforeEach
    void setup() {
        meterRegistry = new SimpleMeterRegistry();
        subscriptionService = new SubscriptionService();
        subscriptionService.subscriptionRepository = subscriptionRepository;
        subscriptionService.planRepository = planRepository;
        subscriptionService.userRepository = userRepository;
        subscriptionService.meterRegistry = meterRegistry;
    }

    @Test
    void deveAlterarAssinaturaParaPlanoPro() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        user.setId(1L);

        Plan freePlan = new Plan();
        freePlan.setCode("FREE");
        freePlan.setName("Plano Gratuito");
        freePlan.setMonthlyPrice(BigDecimal.ZERO);
        freePlan.setAllowsAnalytics(false);

        Plan proPlan = new Plan();
        proPlan.setCode("PRO");
        proPlan.setName("Plano Profissional PRO");
        proPlan.setMonthlyPrice(new BigDecimal("29.90"));
        proPlan.setAllowsAnalytics(true);

        Subscription current = new Subscription(user, freePlan);
        current.setId(3L);

        when(planRepository.findByCode("PRO")).thenReturn(Optional.of(proPlan));
        when(userRepository.findByIdOptional(1L)).thenReturn(Optional.of(user));
        when(subscriptionRepository.findByUserId(1L)).thenReturn(Optional.of(current));

        SubscriptionResponse response = subscriptionService.changeSubscription(1L, new SubscriptionRequest("PRO"));

        assertEquals("PRO", response.planCode());
        assertTrue(response.allowsAnalytics());
        assertEquals("ACTIVE", response.status());
        verify(subscriptionRepository).persist(current);
        assertEquals(1.0, meterRegistry.counter("nullbank.finance.subscriptions.changed", "plan", "PRO").count());
    }

    @Test
    void deveRetornar404QuandoPlanoNaoExiste() {
        when(planRepository.findByCode("ENTERPRISE")).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> subscriptionService.changeSubscription(1L, new SubscriptionRequest("ENTERPRISE")));

        assertEquals(404, ex.getStatus());
    }
}

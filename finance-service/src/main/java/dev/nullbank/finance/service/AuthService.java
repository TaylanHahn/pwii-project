package dev.nullbank.finance.service;

import dev.nullbank.finance.domain.Plan;
import dev.nullbank.finance.domain.Subscription;
import dev.nullbank.finance.domain.User;
import dev.nullbank.finance.repository.PlanRepository;
import dev.nullbank.finance.repository.SubscriptionRepository;
import dev.nullbank.finance.repository.UserRepository;
import dev.nullbank.finance.resource.ApiException;
import dev.nullbank.finance.resource.dto.FinanceDtos.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.elytron.security.common.BcryptUtil;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.util.Set;

@ApplicationScoped
public class AuthService {

    private static final Logger LOG = Logger.getLogger(AuthService.class);

    @Inject
    UserRepository userRepository;

    @Inject
    PlanRepository planRepository;

    @Inject
    SubscriptionRepository subscriptionRepository;

    @Inject
    MeterRegistry meterRegistry;

    /* Cria o usuario já salvando a senha com Bcrypt e vincula ao plano FREE na mesma transação, assim toda conta nova já nasce com uma assinatura ativa */ 
    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new ApiException(409, "Já existe um usuário cadastrado com este e-mail.");
        }

        Plan freePlan = planRepository.findByCode("FREE")
                .orElseThrow(() -> new ApiException(404, "Plano inicial FREE não encontrado no banco."));

        User user = new User(
                request.name(),
                request.email().trim().toLowerCase(),
                BcryptUtil.bcryptHash(request.password())
        );
        userRepository.persist(user);

        Subscription subscription = new Subscription(user, freePlan);
        subscriptionRepository.persist(subscription);

        meterRegistry.counter("nullbank.finance.users.registered").increment();
        LOG.infof("Novo usuário registrado: id=%d, email=%s, plano=FREE", user.getId(), user.getEmail());

        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                freePlan.getCode(),
                user.getCreatedAt()
        );
    }

    /* Valida e-mail e senha e assina o JWT usando a privateKey.pem configurada no properties. */
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ApiException(401, "Credenciais inválidas."));

        if (!BcryptUtil.matches(request.password(), user.getPasswordHash())) {
            meterRegistry.counter("nullbank.finance.auth.failures").increment();
            throw new ApiException(401, "Credenciais inválidas.");
        }

        String token = Jwt.issuer("https://nullbank.dev/issuer")
                .upn(user.getEmail())
                .subject(String.valueOf(user.getId()))
                .groups(Set.of(user.getRole()))
                .expiresIn(Duration.ofHours(4))
                .sign();

        meterRegistry.counter("nullbank.finance.auth.logins").increment();
        LOG.infof("Login realizado com sucesso para userId=%d", user.getId());

        return new AuthResponse(token, "Bearer", user.getId(), user.getEmail(), user.getRole());
    }

    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(404, "Usuário não encontrado."));

        String currentPlan = subscriptionRepository.findByUserId(userId)
                .map(s -> s.getPlan().getCode())
                .orElse("FREE");

        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                currentPlan,
                user.getCreatedAt()
        );
    }
}
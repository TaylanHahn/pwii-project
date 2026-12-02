package dev.nullbank.finance.service;

import dev.nullbank.finance.domain.Category;
import dev.nullbank.finance.domain.User;
import dev.nullbank.finance.repository.CategoryRepository;
import dev.nullbank.finance.repository.TransactionRepository;
import dev.nullbank.finance.repository.UserRepository;
import dev.nullbank.finance.resource.ApiException;
import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.List;

@ApplicationScoped
public class CategoryService {

    private static final Logger LOG = Logger.getLogger(CategoryService.class);

    @Inject
    CategoryRepository categoryRepository;

    @Inject
    TransactionRepository transactionRepository;

    @Inject
    UserRepository userRepository;

    public List<CategoryResponse> listByUser(Long userId) {
        return categoryRepository.listByUserId(userId).stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getDescription()))
                .toList();
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest request) {
        User user = userRepository.findByIdOptional(userId)
                .orElseThrow(() -> new ApiException(404, "Usuário não encontrado."));

        Category category = new Category(request.name().trim(), request.description(), user);
        categoryRepository.persist(category);
        LOG.infof("Categoria criada: id=%d, nome=%s, userId=%d", category.getId(), category.getName(), userId);

        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }

    @Transactional
    public CategoryResponse update(Long userId, Long categoryId, CategoryRequest request) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ApiException(404, "Categoria não encontrada para este usuário."));

        category.setName(request.name().trim());
        category.setDescription(request.description());

        return new CategoryResponse(category.getId(), category.getName(), category.getDescription());
    }

    // antes de excluir vê se já existem transações nessa categoria
    @Transactional
    public void delete(Long userId, Long categoryId) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ApiException(404, "Categoria não encontrada para este usuário."));

        if (transactionRepository.countByCategoryId(categoryId) > 0) {
            throw new ApiException(409, "Não é possível excluir uma categoria que possui transações vinculadas.");
        }

        categoryRepository.delete(category);
    }
}
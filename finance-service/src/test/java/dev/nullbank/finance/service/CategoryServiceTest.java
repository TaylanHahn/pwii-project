package dev.nullbank.finance.service;

import dev.nullbank.finance.domain.Category;
import dev.nullbank.finance.domain.User;
import dev.nullbank.finance.repository.CategoryRepository;
import dev.nullbank.finance.repository.TransactionRepository;
import dev.nullbank.finance.repository.UserRepository;
import dev.nullbank.finance.resource.ApiException;
import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryRequest;
import dev.nullbank.finance.resource.dto.FinanceDtos.CategoryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @Mock
    TransactionRepository transactionRepository;

    @Mock
    UserRepository userRepository;

    @InjectMocks
    CategoryService categoryService;

    @Test
    void deveCriarCategoriaParaUsuarioAutenticado() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        user.setId(1L);
        when(userRepository.findByIdOptional(1L)).thenReturn(Optional.of(user));
        doAnswer(invocation -> {
            Category c = invocation.getArgument(0);
            c.setId(10L);
            return null;
        }).when(categoryRepository).persist(any(Category.class));

        CategoryResponse response = categoryService.create(1L, new CategoryRequest("  Moradia  ", "Aluguel e luz"));

        assertEquals(10L, response.id());
        assertEquals("Moradia", response.name());
        assertEquals("Aluguel e luz", response.description());
        verify(categoryRepository).persist(any(Category.class));
    }

    @Test
    void deveBloquearExclusaoQuandoCategoriaPossuiTransacoes() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        Category category = new Category("Alimentação", "Mercado", user);
        category.setId(5L);

        when(categoryRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(category));
        when(transactionRepository.countByCategoryId(5L)).thenReturn(3L);

        ApiException ex = assertThrows(ApiException.class, () -> categoryService.delete(1L, 5L));

        assertEquals(409, ex.getStatus());
        verify(categoryRepository, never()).delete(any(Category.class));
    }

    @Test
    void deveExcluirCategoriaSemTransacoes() {
        User user = new User("Taylan", "taylan@nullbank.dev", "hash");
        Category category = new Category("Lazer", "Cinema", user);
        category.setId(7L);

        when(categoryRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(category));
        when(transactionRepository.countByCategoryId(7L)).thenReturn(0L);

        categoryService.delete(1L, 7L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void deveRetornar404QuandoCategoriaNaoPertenceAoUsuario() {
        when(categoryRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class,
                () -> categoryService.update(1L, 99L, new CategoryRequest("Nova", null)));

        assertEquals(404, ex.getStatus());
    }
}

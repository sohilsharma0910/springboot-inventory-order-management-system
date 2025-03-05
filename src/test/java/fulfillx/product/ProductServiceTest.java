package fulfillx.product;
    

import fulfillx.order.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        productService = new ProductService(productRepository, orderRepository);
    }

    @Test
    void shouldReturnProductById() {

        Product product = new Product("MacBook Air", 89999, 10);

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        Product result = productService.getProductById(1L);

        assertEquals("MacBook Air", result.getName());
        assertEquals(89999, result.getPrice());
        assertEquals(10, result.getStock());

        verify(productRepository, times(1)).findById(1L);
    }

    @Test
    void shouldThrowWhenProductDoesNotExist() {

        when(productRepository.findById(99L))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> productService.getProductById(99L)
        );

        assertEquals("Product not found", exception.getMessage());
    }

    @Test
    void shouldCreateProduct() {

        Product product = new Product("iPhone", 79999, 20);

        when(productRepository.save(product))
                .thenReturn(product);

        Product result = productService.createProduct(product);

        assertEquals("iPhone", result.getName());

        verify(productRepository).save(product);
    }

    @Test
    void shouldNotDeleteProductWhenOrdersExist() {

        Product product = new Product("MacBook Air", 89999, 10);

        when(productRepository.findById(1L))
                .thenReturn(Optional.of(product));

        when(orderRepository.hasOrdersForProduct(1L))
                .thenReturn(true);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> productService.deleteProduct(1L)
        );

        assertEquals(
                "Cannot delete product because orders exist for it",
                exception.getMessage()
        );

        verify(productRepository, never()).delete(any());
    }
}
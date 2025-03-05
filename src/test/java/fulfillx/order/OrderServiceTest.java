package fulfillx.order;

import fulfillx.product.Product;
import fulfillx.product.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        orderService = new OrderService(
                orderRepository,
                productRepository
        );
    }

    @Test
    void shouldCreateOrderWhenStockIsAvailable() {

        Product product = new Product(
                "MacBook Air",
                89999,
                10
        );

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        Order order = orderService.createOrder(1L, 3);

        assertEquals(3, order.getQuantity());
        assertEquals(7, product.getStock());
        assertEquals(product, order.getProduct());

        verify(productRepository).save(product);
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void shouldRejectOrderWhenStockIsInsufficient() {

        Product product = new Product(
                "MacBook Air",
                89999,
                2
        );

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(1L, 5)
        );

        assertEquals(
                "Not enough stock",
                exception.getMessage()
        );

        verify(orderRepository, never())
                .save(any(Order.class));
    }

    @Test
    void shouldRejectZeroQuantity() {

        Product product = new Product(
                "MacBook Air",
                89999,
                10
        );

        when(productRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(product));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> orderService.createOrder(1L, 0)
        );

        assertEquals(
                "Quantity must be greater than 0",
                exception.getMessage()
        );
    }
}
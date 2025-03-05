package fulfillx.product;

import fulfillx.product.dto.ProductRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void shouldRejectInvalidProduct() throws Exception {

        mockMvc.perform(
                post("/api/products")
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "",
                                  "price": -100,
                                  "stock": -5
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void shouldCreateValidProduct() throws Exception {

        Product product =
                new Product("MacBook Air", 89999, 10);

        when(productService.createProduct(any(Product.class)))
                .thenReturn(product);

        mockMvc.perform(
                post("/api/products")
                        .contentType("application/json")
                        .content("""
                                {
                                  "name": "MacBook Air",
                                  "price": 89999,
                                  "stock": 10
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name")
                .value("MacBook Air"))
        .andExpect(jsonPath("$.stock")
                .value(10));
    }
}
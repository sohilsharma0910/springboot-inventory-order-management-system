package fulfillx.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query(
        value = "SELECT EXISTS (SELECT 1 FROM orders WHERE product_id = :productId)",
        nativeQuery = true
    )
    boolean hasOrdersForProduct(@Param("productId") Long productId);
}
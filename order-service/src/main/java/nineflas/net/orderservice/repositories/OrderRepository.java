package saifi.net.orderservice.repositories;

import saifi.net.orderservice.entities.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<saifi.net.orderservice.entities.Order, String> {
}

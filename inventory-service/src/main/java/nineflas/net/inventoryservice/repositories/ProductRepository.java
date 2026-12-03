package saifi.net.inventoryservice.repositories;


import saifi.net.inventoryservice.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<saifi.net.inventoryservice.entities.Product, String> {
}

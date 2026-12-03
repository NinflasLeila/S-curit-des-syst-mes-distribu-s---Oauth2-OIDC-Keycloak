
package saifi.net.orderservice.web;

import lombok.RequiredArgsConstructor;
import saifi.net.orderservice.entities.Order;
import saifi.net.orderservice.entities.ProductItem;
import saifi.net.orderservice.feign.InventoryRestClient;
import saifi.net.orderservice.repositories.OrderRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderRestController {
    @Autowired
    private  OrderRepository orderRepository;
    @Autowired
    private  InventoryRestClient inventoryRestClient;

    @GetMapping("/orders")
    public List<Order> findAllOrders() {
        List<Order> allOrders = orderRepository.findAll();

        allOrders.forEach(o -> {
            o.getProductItems().forEach(pi -> {
                pi.setProduct(
                        inventoryRestClient.findProductById(pi.getProductId())
                );
            });
        });

        return allOrders;
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<Order> findOrderById(@PathVariable String id) {
        return orderRepository.findById(id)
                .map(order -> {
                    order.getProductItems().forEach(pi -> {
                        pi.setProduct(
                                inventoryRestClient.findProductById(pi.getProductId())
                        );
                    });
                    return ResponseEntity.ok(order);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}

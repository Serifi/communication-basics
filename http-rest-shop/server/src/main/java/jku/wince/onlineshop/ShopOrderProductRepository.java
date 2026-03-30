package jku.wince.onlineshop;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ShopOrderProductRepository extends JpaRepository<ShopOrderProduct, Long> {
}

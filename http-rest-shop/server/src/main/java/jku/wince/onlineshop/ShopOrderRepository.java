package jku.wince.onlineshop;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
    @Query("SELECT so FROM ShopOrder so WHERE so.customerNo = :customerNo")
    List<ShopOrder> findAllByCustomerNo(@Param("customerNo") Long customerNo);
}
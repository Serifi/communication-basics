package jku.wince.onlineshop;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
public class ShopOrder {
    @Id
    @GeneratedValue
    private Long id;
    private Long customerNo;
    private LocalDate creationDate;
    private ShopOrderStatus soStatus;
    private ShopOrderPayment soPayment;

    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, mappedBy = "shopOrder")
    private Set<ShopOrderProduct> productPositions;

    public ShopOrder() {
    }

    public ShopOrder(Long customerNo, LocalDate creationDate, ShopOrderPayment soPayment) {
        this.customerNo = customerNo;
        this.creationDate = creationDate;
        this.soStatus = ShopOrderStatus.erstellt;
        this.soPayment = soPayment;
        this.productPositions = new HashSet<>();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCustomerNo() {
        return customerNo;
    }

    public void setCustomerNo(Long customerNo) {
        this.customerNo = customerNo;
    }

    public LocalDate getCreationDate() {
        return creationDate;
    }

    public void setCreationDate(LocalDate creationDate) {
        this.creationDate = creationDate;
    }

    public ShopOrderStatus getSoStatus() {
        return soStatus;
    }

    public void setSoStatus(ShopOrderStatus soStatus) {
        this.soStatus = soStatus;
    }

    public ShopOrderPayment getSoPayment() {
        return soPayment;
    }

    public void setSoPayment(ShopOrderPayment soPayment) {
        this.soPayment = soPayment;
    }

    public Set<ShopOrderProduct> getProductPositions() {
        return productPositions;
    }

    public void setProductPositions(Set<ShopOrderProduct> productPositions) {
        this.productPositions = productPositions;
    }

    @Override
    public String toString() {
        return "id:" + id +
                ", customerNo:" + customerNo +
                ", creationDate:" + creationDate +
                ", soStatus:" + soStatus +
                ", soPayment:" + soPayment;
    }
}
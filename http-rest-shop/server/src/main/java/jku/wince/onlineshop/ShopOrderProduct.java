package jku.wince.onlineshop;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.util.Arrays;

@Entity
public class ShopOrderProduct {
    @Id
    @GeneratedValue
    private Long id;

    private String name;
    private Integer amount;
    private Double price;

    @Column(nullable = true)
    private String skiColor;

    @Column(nullable = true)
    private Double skiLength;

    @Column(nullable = true)
    @Lob
    private byte[] image;
    private String imageName;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "shopOrder_id")
    @JsonIgnore
    private ShopOrder shopOrder;

    public ShopOrderProduct() {
    }

    public ShopOrderProduct(String name, Integer amount, Double price, String skiColor, Double skiLength) {
        this.name = name;
        this.amount = amount;
        this.price = price;
        this.skiColor = skiColor;
        this.skiLength = skiLength;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public String getSkiColor() {
        return skiColor;
    }

    public void setSkiColor(String skiColor) {
        this.skiColor = skiColor;
    }

    public Double getSkiLength() {
        return skiLength;
    }

    public void setSkiLength(Double skiLength) {
        this.skiLength = skiLength;
    }

    public byte[] getImage() {
        return image;
    }

    public void setImage(byte[] image) {
        this.image = image;
    }

    public ShopOrder getShopOrder() {
        return shopOrder;
    }

    public void setShopOrder(ShopOrder shopOrder) {
        this.shopOrder = shopOrder;
    }

    public String getImageName() {
        return imageName;
    }

    public void setImageName(String imageName) {
        this.imageName = imageName;
        try {
            ClassPathResource classPathResource = new ClassPathResource("static/" + imageName);
            this.image = StreamUtils.copyToByteArray(classPathResource.getInputStream());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public String toString() {
        return "name: " + name +
                ", amount: " + amount +
                ", price: " + price +
                ", skiColor: " + skiColor +
                ", skiLength: " + skiLength +
                ", image: " + Arrays.toString(image) +
                ", imageName: " + imageName;
    }
}
package jku.wince.onlineshop;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

@SpringBootApplication
public class OnlineShopApplication {
	private static final Logger log = LoggerFactory.getLogger(OnlineShopApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(OnlineShopApplication.class, args);
	}

	@Bean
	CommandLineRunner initDatabase(final ShopOrderRepository repositorySO, final ShopOrderProductRepository repositorySOP) {
		return (args) -> {
			repositorySO.deleteAll();

			//unterschiedliches Datum zu Testzwecken, ansonsten nicht im Konstruktur übergeben und LocalDate.now() in ShopOrder
			ShopOrder order1 = new ShopOrder(1L, LocalDate.now().plusDays(1), ShopOrderPayment.PayPal);
			ShopOrder order2 = new ShopOrder(1L, LocalDate.now().plusDays(3), ShopOrderPayment.PayPal);
			ShopOrder order3 = new ShopOrder(3L, LocalDate.now().plusDays(5), ShopOrderPayment.PayPal);

			order1 = repositorySO.save(order1);
			order2 = repositorySO.save(order2);
			order3 = repositorySO.save(order3);

			ShopOrderProduct product1 = new ShopOrderProduct("Product1", 1, 1.1, "Red", 160.0);
			ShopOrderProduct product2 = new ShopOrderProduct("Product2", 2, 2.2, "Blue", 170.0);
			ShopOrderProduct product3 = new ShopOrderProduct("Product3", 3, 3.3, "Green", 180.0);
			product1.setImageName("img.png");
			product2.setImageName("img.png");
			product3.setImageName("img.png");

			order1.setProductPositions(new HashSet<>(List.of(product1)));
			order2.setProductPositions(new HashSet<>(List.of(product2)));
			order3.setProductPositions(new HashSet<>(List.of(product3)));

			product1.setShopOrder(order1);
			product2.setShopOrder(order2);
			product3.setShopOrder(order3);

			repositorySOP.save(product1);
			repositorySOP.save(product2);
			repositorySOP.save(product3);

			//Ausgabe zu Testzwecken
			repositorySO.findAll().forEach(shopOrder -> {
				log.info(shopOrder.toString());
				log.info(shopOrder.getProductPositions().toString());
			});
		};
	}
}

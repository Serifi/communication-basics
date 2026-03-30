package jku.wince.onlineshop;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

@RestController
public class ShopOrderController {
    @Autowired
    private PasswordEncoder passwordEncoder;
    private final ShopOrderRepository repositorySO;
    private final ShopOrderProductRepository repositorySOP;
    private final UserDetailsService userDetailsService;

    public ShopOrderController(final ShopOrderRepository repositorySO, ShopOrderProductRepository repositorySOP, UserDetailsService userDetailsService) {
        this.repositorySO = repositorySO;
        this.repositorySOP = repositorySOP;
        this.userDetailsService = userDetailsService;
    }

    /**
      @params sort: true oder false, ob die Bestellungen sortiert werden soll
      @params sortOrder: asc oder desc, in welcher Reihenfolge die Bestellungen sortiert werden sollen */
    @GetMapping("/orders")
    public List<ShopOrder> getOrders(@RequestParam(name = "sort", defaultValue = "false") boolean sort,
                                     @RequestParam(name = "sortOrder", defaultValue = "asc") String sortOrder) {
        if (sort) return repositorySO.findAll(Sort.by(new Sort.Order(sortOrder.equalsIgnoreCase("desc") ?
                Sort.Direction.DESC : Sort.Direction.ASC, "creationDate")));
        else return repositorySO.findAll();
    }

    /**
     @params customerNo: -1 oder Kundennummer, ob die Bestellungen für einen Kunden gefiltert werden sollen
     @params sort: true oder false, ob die Bestellungen sortiert werden soll
     @params sortOrder: asc oder desc, in welcher Reihenfolge die Bestellungen sortiert werden sollen */
    @GetMapping("/ordersByCustomer")
    public ResponseEntity<?> getOrdersByCustomer(@RequestParam(name = "customerNo", defaultValue = "-1") Long customerNo,
                                                 @RequestParam(name = "sort", defaultValue = "false") boolean sort,
                                                 @RequestParam(name = "sortOrder", defaultValue = "asc") String sortOrder) {
        List<ShopOrder> orders;
        if (customerNo != -1) {
            orders = repositorySO.findAllByCustomerNo(customerNo);
            if (orders.isEmpty()) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("There are no orders linked with the customer's ID: " + customerNo);
            if (sort) {
                orders = orders.stream().sorted((o1, o2) -> {
                    if ((sortOrder.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC) == Sort.Direction.ASC)
                        return o1.getCreationDate().compareTo(o2.getCreationDate());
                    else
                        return o2.getCreationDate().compareTo(o1.getCreationDate());
                }).collect(Collectors.toList());
            }
        } else return ResponseEntity.badRequest().body("There is no customer linked with the given ID: " + customerNo);
        return ResponseEntity.ok(orders);
    }

    /**
     @params so: ShopOrder, welche hinzugefügt werden soll */
    @PostMapping("/createOrder")
    public ResponseEntity<?> createOrder(@RequestBody ShopOrder so) {
        for (ShopOrderProduct product : so.getProductPositions()) {
            Double skiLength = product.getSkiLength();
            if (skiLength != null && (skiLength < 130 || skiLength > 210))
                return ResponseEntity.badRequest().body("The ski length for " + product.getName() + " is not valid (130 - 210)");
        }
        ShopOrder newShopOrder = new ShopOrder(so.getCustomerNo(), so.getCreationDate(), so.getSoPayment());
        newShopOrder = repositorySO.save(newShopOrder);

        for (ShopOrderProduct product : so.getProductPositions()){
            ShopOrderProduct newShopOrderProduct = new ShopOrderProduct(product.getName(), product.getAmount(), product.getPrice(), product.getSkiColor(), product.getSkiLength());
            //Bild entweder als ByteArray oder Bildname aus resources übergeben
            newShopOrderProduct.setImage(product.getImage() != null ? product.getImage() : null);
            newShopOrderProduct.setImageName(product.getImageName() != null ? product.getImageName() : null);
            newShopOrderProduct.setShopOrder(newShopOrder);
            repositorySOP.save(newShopOrderProduct);
        }

        return ResponseEntity.ok("We've just created a new order, and it's been assigned the ID: " + newShopOrder.getId());
    }

    /**
     @params id: ID der Bestellung, welche storniert werden soll */
    @PutMapping("/cancelOrder/{id}")
    public ResponseEntity<?> cancelOrder(@PathVariable Long id) {
        ShopOrder so = repositorySO.findById(id).orElse(null);
        if (so == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("There is no order matching the ID: " + id);
        else {
            so.setSoStatus(ShopOrderStatus.storniert);
            return ResponseEntity.ok(repositorySO.save(so));
        }
    }

    /**
     @params id: ID der Bestellung, welche den Status übernehmen soll
     @params status: Status der Bestellung, welcher ShopOrderStatus entsprechen muss */
    @PutMapping("/setStatus/{id}")
    public ResponseEntity<?> setStatus(@PathVariable Long id, @RequestParam String status) {
        ShopOrder so = repositorySO.findById(id).orElse(null);
        if (so == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("There is no order matching the ID: " + id);
        try {
            if (EnumSet.of(ShopOrderStatus.erstellt, ShopOrderStatus.inBearbeitung,
                            ShopOrderStatus.inAuslieferung, ShopOrderStatus.erhalten,
                            ShopOrderStatus.storniert, ShopOrderStatus.abgeschlossen).contains(ShopOrderStatus.valueOf(status))) {
                so.setSoStatus(ShopOrderStatus.valueOf(status));
                ShopOrder savedOrder = repositorySO.save(so);
                return ResponseEntity.ok(savedOrder);
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("""
                        Invalid status. Please choose from the following options:\s
                        - inBearbeitung\s
                        - inAuslieferung\s
                        - erhalten\s
                        - storniert\s
                        - abgeschlossen\s
                        """);
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("""
                        Invalid status. Please choose from the following options:\s
                        - inBearbeitung\s
                        - inAuslieferung\s
                        - erhalten\s
                        - storniert\s
                        - abgeschlossen\s
                        """);
        }
    }

    /**
     @params id: ID der Bestellung, welche gelöscht werden soll */
    @DeleteMapping("/deleteOrder/{id}")
    public ResponseEntity<?> deleteOrder(@PathVariable Long id) {
        boolean isRemoved = repositorySO.existsById(id);

        if (!isRemoved) return ResponseEntity.status(HttpStatus.NOT_FOUND).body("There is no order matching the ID: " + id);
        else {
            repositorySO.deleteById(id);
            return ResponseEntity.status(HttpStatus.OK).body("The order with ID: " + id + " has been successfully deleted");
        }
    }

    @DeleteMapping("/deleteAllOrders")
    public ResponseEntity<?> deleteAllOrders() {
        repositorySO.deleteAll();
        repositorySOP.deleteAll();
        return ResponseEntity.status(HttpStatus.OK).body("All orders have been deleted");
    }

    //um im Client zu prüfen, ob der User existiert
    @GetMapping("/authenticateUser")
    public ResponseEntity<?> authenticateUser(@RequestHeader("Authorization") String authorizationHeader) {
        String[] credentials = new String(java.util.Base64.getDecoder().decode(authorizationHeader.substring("Basic".length()).trim())).split(":", 2);
        UserDetails userDetails = userDetailsService.loadUserByUsername(credentials[0]);
        if (passwordEncoder.matches(credentials[1], userDetails.getPassword())) return ResponseEntity.status(HttpStatus.OK).body("Credentials valid!");
        else return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Credentials invalid!");
    }
}
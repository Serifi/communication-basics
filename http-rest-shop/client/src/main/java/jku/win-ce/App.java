package at.jku;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.*;

public class App {
    private static final String BASE_URL = "http://localhost:8080";
    private static final Scanner scanner = new Scanner(System.in);
    private static String username;
    private static String password;

    public static void main(String[] args) {
        HttpClient httpClient = HttpClient.newHttpClient();
        boolean authenticated = false;

        while (true) {
            if (!authenticated) {
                System.out.println("\nLOGIN");
                System.out.print("Username (admin, employee, customer): ");
                username = scanner.next();
                System.out.print("Password (1234): ");
                password = scanner.next();
                if (authenticateUser(username, password, httpClient)) {
                    System.out.println("Login successful!");
                    authenticated = true;
                } else {
                    System.out.println("Invalid credentials. Please try again.");
                }
            } else {
                System.out.println("\nONLINE SHOP MENU");
                System.out.println("1. Create an order");
                System.out.println("2. List all orders for a customer");
                System.out.println("3. List all orders for a customer sorted by creation date");
                System.out.println("4. Cancel an order");
                System.out.println("5. Log out");
                System.out.print("Enter your choice (1-5): ");

                int menuChoice;
                while (true) {
                    try {
                        menuChoice = scanner.nextInt();
                        break;
                    } catch (InputMismatchException e) {
                        System.out.print("Invalid input. Please enter a valid number (1-5): ");
                        scanner.next();
                    }
                }

                switch (menuChoice) {
                    case 1:
                        Long customerNo = getCustomerNo();
                        int paymentMethodCode = getPaymentMethod();
                        String paymentMethod = switch (paymentMethodCode) {
                            case 1 -> "PayPal";
                            case 2 -> "Kreditkarte";
                            case 3 -> "epsUeberweisung";
                            default -> null;
                        };

                        List<String> productJsonList = new ArrayList<>();

                        do {
                            System.out.print("Do you want to add a product? (Y/N): ");
                            String response = scanner.next();

                            if (response.equalsIgnoreCase("N")) {
                                if (productJsonList.isEmpty()) {
                                    System.out.println("Please add at least one product before proceeding.");
                                    continue;
                                } else break;
                            }

                            System.out.print("Enter product name: ");
                            String productName = scanner.next();
                            Integer productAmount = getProductAmount();
                            Double productPrice = getProductPrice();

                            String productSkiColor = null;
                            System.out.print("Enter product ski color (or type 0 if not applicable): ");
                            String skiColorInput = scanner.next();
                            scanner.nextLine();
                            if (!skiColorInput.equals("0")) productSkiColor = skiColorInput;

                            Double productSkiLength = null;
                            while (true) {
                                System.out.print("Enter product ski length (or type 0 if not applicable): ");
                                String skiLengthInput = scanner.next();

                                if (skiColorInput.equals("0")) break;
                                try {
                                    double skiLength = Double.parseDouble(skiLengthInput);
                                    if (skiLength >= 130 && skiLength <= 210){
                                        productSkiLength = skiLength;
                                        break;
                                    }
                                    else System.out.println("Invalid ski length. Please enter a value between 130 and 210.");
                                } catch (NumberFormatException e) {
                                    System.out.println("Invalid input for ski length. Please enter a valid number.");
                                }
                            }

                            String image = getImage();
                            productJsonList.add("{"
                                            + "\"name\":\"" + productName + "\","
                                            + "\"amount\":" + productAmount + ","
                                            + "\"price\":" + productPrice
                                            + (productSkiColor != null ? ",\"skiColor\":\"" + productSkiColor + "\"" : "")
                                            + (productSkiLength != null ? ",\"skiLength\":" + productSkiLength : "")
                                            + (!image.isEmpty() ? image + "}" : "}")
                            );
                        } while (true);
                        createOrder("{"
                                + "\"customerNo\":" + customerNo
                                + ",\"creationDate\":\"" + LocalDate.now() + "\""
                                + ",\"soPayment\":\"" + paymentMethod + "\""
                                + ",\"productPositions\":" + "[" + String.join(",", productJsonList) + "]"
                                + "}", httpClient);
                        break;
                    case 2:
                        listOrdersByCustomer(getCustomerNo(), httpClient);
                        break;
                    case 3:
                        long customerNo2 = getCustomerNo();
                        String sortOrder;
                        while (true) {
                            try {
                                System.out.print("Enter sort order (1 for ascending or 2 for descending): ");
                                int sortOrderCode = scanner.nextInt();
                                if (sortOrderCode == 1) {
                                    sortOrder = "asc";
                                    break;
                                } else if (sortOrderCode == 2) {
                                    sortOrder = "desc";
                                    break;
                                } else System.out.println("Invalid input. Please enter 1 for ascending or 2 for descending.");
                            } catch (InputMismatchException e) {
                                System.out.println("Invalid input. Please enter a valid number.");
                                scanner.next();
                            }
                        }
                        listOrdersByCustomerSortedByCreationDate(customerNo2, sortOrder, httpClient);
                        break;
                    case 4:
                        long orderId;
                        while (true) {
                            try {
                                System.out.print("Enter order ID: ");
                                orderId = scanner.nextLong();
                                break;
                            } catch (InputMismatchException e) {
                                System.out.println("Invalid input. Please enter a valid number.");
                                scanner.next();
                            }
                        }
                        cancelOrder(orderId, httpClient);
                        break;
                    case 5:
                        authenticated = false;
                        break;
                    default:
                        System.out.println("Invalid. Please enter a number from 1 to 5");
                }
            }
        }
    }

    private static void createOrder(String orderJson, HttpClient httpClient) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(BASE_URL + "/createOrder"))
                    .header("Authorization", "Basic " + encodeBasicAuthCredentials(username, password))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(orderJson))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) System.out.println(response.body());
            else System.out.println("Failed to create order; status code: " + response.statusCode());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void listOrdersByCustomer(Long customerNo, HttpClient httpClient) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(BASE_URL + "/ordersByCustomer" + "?customerNo=" + customerNo))
                    .header("Authorization", "Basic " + encodeBasicAuthCredentials(username, password))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) printPretty(response.body());
            else System.out.println(response.body());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void listOrdersByCustomerSortedByCreationDate(Long customerNo, String sortOrder, HttpClient httpClient) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(BASE_URL + "/ordersByCustomer" + "?customerNo=" + customerNo + "&sort=" + true + "&sortOrder=" + sortOrder))
                    .header("Authorization", "Basic " + encodeBasicAuthCredentials(username, password))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) printPretty(response.body());
            else System.out.println(response.body());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void cancelOrder(long id, HttpClient httpClient) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(BASE_URL + "/cancelOrder/" + id))
                    .header("Authorization", "Basic " + encodeBasicAuthCredentials(username, password))
                    .method("PUT", HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) printPretty(response.body());
            else System.out.println(response.body());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String encodeBasicAuthCredentials(String username, String password) {
        String credentials = username + ":" + password;
        return Base64.getEncoder().encodeToString(credentials.getBytes());
    }

    private static boolean authenticateUser(String username, String password, HttpClient httpClient) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(new URI(BASE_URL + "/authenticateUser"))
                    .header("Authorization", "Basic " + encodeBasicAuthCredentials(username, password))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void printPretty(String responseBody) throws JsonProcessingException {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
        Object json = objectMapper.readValue(responseBody, Object.class);
        ObjectWriter writer = objectMapper.writerWithDefaultPrettyPrinter();
        System.out.println(writer.writeValueAsString(json));
    }

    private static long getCustomerNo() {
        long input;
        while (true) {
            System.out.print("Enter customer number: ");
            try {
                input = scanner.nextLong();
                return input;
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a valid number.");
                scanner.next();
            }
        }
    }

    private static int getPaymentMethod() {
        int paymentMethod;
        while (true) {
            System.out.print("Enter order payment method (1 for PayPal, 2 for Kreditkarte, or 3 for EPS-Überweisung): ");
            try {
                paymentMethod = scanner.nextInt();
                if (paymentMethod >= 1 && paymentMethod <= 3) return paymentMethod;
                else System.out.println("Invalid payment method code. Please enter 1, 2, or 3.");
            } catch (InputMismatchException e) {
                System.out.println("Invalid input. Please enter a valid number.");
                scanner.next();
            }
        }
    }

    private static int getProductAmount() {
        while (true) {
            System.out.print("Enter product amount: ");
            if (scanner.hasNextInt()) {
                int productAmount = scanner.nextInt();
                if (productAmount > 0) return productAmount;
                else System.out.println("Please enter a positive product amount.");
            } else {
                System.out.println("Invalid input. Please enter a valid integer for product amount.");
                scanner.next();
            }
        }
    }

    private static double getProductPrice() {
        while (true) {
            System.out.print("Enter product price: ");
            if (scanner.hasNextDouble()) {
                double productPrice = scanner.nextDouble();
                if (productPrice > 0) return productPrice;
                else System.out.println("Please enter a positive product price.");
            } else {
                System.out.println("Invalid input. Please enter a valid double for product price.");
                scanner.next();
            }
        }
    }

    private static String getImage() {
        while (true) {
            int option = -1;
            while (option == -1){
                try {
                    System.out.print("Enter image option (0 for no image, 1 for image name, 2 for image as byte array): ");
                    option = scanner.nextInt();
                    scanner.nextLine();
                } catch (InputMismatchException e) {
                    System.out.println("Invalid option. Please enter 0, 1, or 2.");
                    scanner.nextLine();
                }
            }

            switch (option) {
                case 0 -> {
                    return "";
                }
                case 1 -> {
                    System.out.print("Enter image name (img.png): ");
                    String imageName = scanner.next();
                    try {
                        new ClassPathResource("static/" + imageName).getFile();
                        return ",\"imageName\":\"" + imageName + "\"";
                    } catch (IOException e) {
                        System.out.println("Image does not exist. Please try again.");
                    }
                }
                case 2 -> {
                    System.out.print("Enter image as byte array: ");
                    String image = scanner.next();
                    try {
                        return ",\"image\":\"" + Base64.getEncoder().encodeToString(Base64.getDecoder().decode(image)) + "\"";
                    } catch (IllegalArgumentException e) {
                        System.out.println("Invalid byte array. Please try again.");
                    }
                }
                default -> System.out.println("Invalid option. Please enter 0, 1, or 2.");
            }
        }
    }
}
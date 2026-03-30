package jku.wince;

import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.util.concurrent.CountDownLatch;

@SpringBootApplication
public class Application {

    public static void main(String... args) {
        SpringApplication.run(Application.class, args);
    }

    private MqttClient getClient() throws MqttException {
        MqttClient client = new MqttClient("tcp://localhost:1883", MqttClient.generateClientId(), new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setUserName("k12242893");
        options.setPassword("758694213awsd".toCharArray());
        client.connect(options);
        return client;
    }

    @Bean
    public JavaDelegate subscribeBarcode() {
        return execution -> {
            try {
                final MqttClient client = getClient();
                final CountDownLatch latch = new CountDownLatch(1);
                final StringBuilder builder = new StringBuilder();
                final String barcode = (String) execution.getVariable("barcode");
                client.subscribeWithResponse("Barcode", (topic, message) -> {
                    final String barcodeScan = new String(message.getPayload());
                    if (barcodeScan.equals(barcode)){
                        builder.append(barcodeScan);
                        latch.countDown();
                    }
                });
                latch.await();
                execution.setVariable("barcode", builder.toString());
                client.disconnect();
                client.close();
            } catch (MqttException e) {
                System.out.println("Failed to connect to MQTT server!");
                throw new RuntimeException(e);
            }
        };
    }

    @Bean
    public JavaDelegate publishPressing() {
        return execution -> {
            try {
                final MqttClient client = getClient();
                client.publish("Destination", "Pressing".getBytes(), 1, false);
                client.disconnect();
                client.close();
            } catch (MqttException e) {
                System.out.println("Failed to connect to MQTT server!");
                throw new RuntimeException(e);
            }
        };
    }

    @Bean
    public JavaDelegate publishGrinding1() {
        return execution -> {
            try {
                final MqttClient client = getClient();
                client.publish("Destination", "Grinding1".getBytes(), 1, false);
                client.disconnect();
                client.close();
            } catch (MqttException e) {
                System.out.println("Failed to connect to MQTT server!");
                throw new RuntimeException(e);
            }
        };
    }

    @Bean
    public JavaDelegate subscribeGrinding_Machine_1() {
        return execution -> {
            try {
                final MqttClient client = getClient();
                final CountDownLatch latch = new CountDownLatch(1);
                final StringBuilder builder = new StringBuilder();
                client.subscribeWithResponse("Grinding_Machine_1", (topic, message) -> {
                    final String qualityResult = new String(message.getPayload());
                    if (qualityResult.equalsIgnoreCase("true") || qualityResult.equalsIgnoreCase("false")){
                        builder.append(qualityResult.toLowerCase());
                        latch.countDown();
                    }
                });
                latch.await();
                execution.setVariable("isQualitySufficient", Boolean.parseBoolean(builder.toString()));
                client.disconnect();
                client.close();
            } catch (MqttException e) {
                System.out.println("Failed to connect to MQTT server!");
                throw new RuntimeException(e);
            }
        };
    }
}
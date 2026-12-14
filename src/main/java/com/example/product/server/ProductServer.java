package com.example.product.server;

import com.example.product.repository.ProductRepository;
import io.grpc.Server;
import io.grpc.ServerBuilder;

import java.util.concurrent.TimeUnit;

/** Creates and starts the gRPC Product Service server on localhost:9090. */
public class ProductServer {

    public static final int PORT = 9090;

    public static void main(String[] args) throws Exception {
        ProductRepository repository = new ProductRepository();
        ProductServiceImpl service = new ProductServiceImpl(repository);

        Server server = ServerBuilder.forPort(PORT)
                .addService(service)
                .build()
                .start();

        System.out.println("ProductServer started on localhost:" + PORT);
        System.out.println("Artificial delay (deadline test): "
                + (ProductServiceImpl.SIMULATE_DELAY ? "ENABLED" : "disabled"));

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down ProductServer...");
            server.shutdown();
            try {
                if (!server.awaitTermination(5, TimeUnit.SECONDS)) {
                    server.shutdownNow();
                }
            } catch (InterruptedException e) {
                server.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("ProductServer stopped.");
        }));

        server.awaitTermination();
    }
}

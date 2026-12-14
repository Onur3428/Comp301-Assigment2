package com.example.product.client;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.google.protobuf.InvalidProtocolBufferException;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;

/**
 * gRPC client for the Product Service.
 *
 * Demonstrates unary calls, NOT_FOUND handling, a two-second deadline,
 * server-streaming consumption, Protobuf serialization and the evolved
 * rating field. The channel is always shut down in a finally block.
 */
public class ProductClient {

    public static final String HOST = "localhost";
    public static final int PORT = 9090;

    private static final int[] EXISTING_IDS = {101, 201, 301};
    private static final int UNKNOWN_ID = 999;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    public static void main(String[] args) throws Exception {
        // Task 5.1 does not need the server, so it runs first.
        serializationDemo();

        ManagedChannel channel = ManagedChannelBuilder.forAddress(HOST, PORT)
                .usePlaintext()
                .build();
        try {
            ProductServiceGrpc.ProductServiceBlockingStub stub = ProductServiceGrpc.newBlockingStub(channel);

            getProducts(stub);
            getAvailableProducts(stub);
            notFoundDemo(stub);
            deadlineDemo(stub);
            streamProducts(stub);
        } finally {
            // Task 4.1: close the channel gracefully.
            channel.shutdown();
            if (!channel.awaitTermination(5, TimeUnit.SECONDS)) {
                channel.shutdownNow();
            }
            System.out.println("\nChannel closed.");
        }
    }

    // ---------------------------------------------------------------- Task 4.1

    private static void getProducts(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        header("Task 4.1 - GetProduct (unary) for existing IDs");
        for (int id : EXISTING_IDS) {
            try {
                Product product = stub.getProduct(ProductRequest.newBuilder().setProductId(id).build());
                printProductDetails(product);
            } catch (StatusRuntimeException e) {
                System.out.printf("GetProduct(%d) failed: %s%n", id, describe(e));
            }
        }
    }

    private static void getAvailableProducts(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        header("Task 4.1 - GetAvailableProducts (unary, one list response)");
        try {
            ProductListResponse response = stub.getAvailableProducts(ProductListRequest.newBuilder().build());
            System.out.println("Received " + response.getProductsCount() + " available products:");
            for (Product product : response.getProductsList()) {
                printProductLine(product);
            }
        } catch (StatusRuntimeException e) {
            System.out.println("GetAvailableProducts failed: " + describe(e));
        }
    }

    // ---------------------------------------------------------------- Task 4.2

    private static void notFoundDemo(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        header("Task 4.2 - Error handling (unknown product ID " + UNKNOWN_ID + ")");
        try {
            Product product = stub.getProduct(ProductRequest.newBuilder().setProductId(UNKNOWN_ID).build());
            System.out.println("Unexpected: product returned: " + product.getName());
        } catch (StatusRuntimeException e) {
            Status.Code code = e.getStatus().getCode();
            System.out.println("Caught StatusRuntimeException");
            System.out.println("  status code : " + code);
            System.out.println("  description : " + e.getStatus().getDescription());
            System.out.println(code == Status.Code.NOT_FOUND
                    ? "  VERIFIED: status is NOT_FOUND"
                    : "  UNEXPECTED: status is not NOT_FOUND");
        }
    }

    // ---------------------------------------------------------------- Task 4.3

    private static void deadlineDemo(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        header("Task 4.3 - GetProduct with a two-second deadline");
        try {
            // The deadline is fixed when the stub is created, so create it just before the call.
            Product product = stub
                    .withDeadlineAfter(2, TimeUnit.SECONDS)
                    .getProduct(ProductRequest.newBuilder().setProductId(102).build());
            System.out.println("Response received within the deadline:");
            printProductDetails(product);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED) {
                System.out.println("Caught StatusRuntimeException: DEADLINE_EXCEEDED");
                System.out.println("  The server did not answer within 2 seconds; the call was cancelled.");
                System.out.println("  description : " + e.getStatus().getDescription());
            } else {
                System.out.println("Call failed with status " + describe(e));
            }
        }
    }

    // ---------------------------------------------------------------- Task 4.4

    private static void streamProducts(ProductServiceGrpc.ProductServiceBlockingStub stub) {
        header("Task 4.4 - StreamProducts (server streaming)");
        try {
            // The blocking stub returns an Iterator; hasNext() blocks until the next
            // message arrives, so each product is printed as soon as it is received.
            Iterator<Product> stream = stub.streamProducts(ProductListRequest.newBuilder().build());
            int count = 0;
            while (stream.hasNext()) {
                Product product = stream.next();
                count++;
                System.out.printf("[%s] received #%d: ", LocalTime.now().format(TIME), count);
                printProductLine(product);
            }
            System.out.println("Stream completed. Total products received: " + count);
        } catch (StatusRuntimeException e) {
            System.out.println("StreamProducts failed: " + describe(e));
        }
    }

    // ---------------------------------------------------------------- Task 5.1

    private static void serializationDemo() throws InvalidProtocolBufferException {
        header("Task 5.1 - Protobuf serialization / deserialization");
        ProductRequest request = ProductRequest.newBuilder()
                .setProductId(150)
                .build();

        byte[] data = request.toByteArray();
        System.out.print("Serialized ProductRequest(productId=150): ");
        for (byte value : data) {
            System.out.printf("%02X ", value & 0xFF);
        }
        System.out.println();

        ProductRequest decoded = ProductRequest.parseFrom(data);
        System.out.println("Decoded productId: " + decoded.getProductId());
        System.out.println(decoded.getProductId() == 150
                ? "VERIFIED: decoded ID is 150"
                : "ERROR: decoded ID is not 150");
    }

    // ---------------------------------------------------------------- helpers

    private static String describe(StatusRuntimeException e) {
        return e.getStatus().getCode() + " - " + e.getStatus().getDescription();
    }

    private static void header(String title) {
        System.out.println();
        System.out.println("=== " + title + " ===");
    }

    private static void printProductDetails(Product p) {
        System.out.println("Product " + p.getProductId());
        System.out.println("  name        : " + p.getName());
        System.out.println("  description : " + p.getDescription());
        System.out.printf("  price       : %.2f%n", p.getPrice());
        System.out.println("  available   : " + p.getAvailable());
        System.out.println("  category    : " + p.getCategory());
        System.out.printf("  rating      : %.1f%n", p.getRating());   // Task 5.2
    }

    private static void printProductLine(Product p) {
        System.out.printf("%d | %-20s | %-11s | %9.2f | available=%-5b | rating=%.1f%n",
                p.getProductId(), p.getName(), p.getCategory(), p.getPrice(), p.getAvailable(), p.getRating());
    }
}

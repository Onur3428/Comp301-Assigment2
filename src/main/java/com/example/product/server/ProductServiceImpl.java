package com.example.product.server;

import com.example.product.Product;
import com.example.product.ProductListRequest;
import com.example.product.ProductListResponse;
import com.example.product.ProductRequest;
import com.example.product.ProductServiceGrpc;
import com.example.product.repository.ProductRepository;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

import java.util.List;
import java.util.Optional;

/**
 * gRPC implementation of ProductService.
 *
 * - GetProduct: unary response; NOT_FOUND for an unknown ID.
 * - GetAvailableProducts: one response containing all available products.
 * - StreamProducts: sends available products individually to the observer.
 */
public class ProductServiceImpl extends ProductServiceGrpc.ProductServiceImplBase {

    /**
     * Task 4.3: controlled artificial delay used to test the client deadline.
     * DISABLED by default. Enable it by starting the server with
     * -DsimulateDelay=true ; GetProduct then sleeps longer than the
     * client's two-second deadline.
     */
    static final boolean SIMULATE_DELAY = Boolean.getBoolean("simulateDelay");
    static final long ARTIFICIAL_DELAY_MS = 3000;

    /** Small pause between streamed messages so arrival one-by-one is visible. */
    static final long STREAM_INTERVAL_MS = 500;

    private final ProductRepository repository;

    public ProductServiceImpl(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public void getProduct(ProductRequest request, StreamObserver<Product> responseObserver) {
        try {
            if (SIMULATE_DELAY) {
                System.out.printf("[server] GetProduct(%d): simulating %d ms delay%n",
                        request.getProductId(), ARTIFICIAL_DELAY_MS);
                Thread.sleep(ARTIFICIAL_DELAY_MS);
            }

            Optional<Product> product = repository.findById(request.getProductId());
            if (product.isEmpty()) {
                System.out.printf("[server] GetProduct(%d): NOT_FOUND%n", request.getProductId());
                responseObserver.onError(Status.NOT_FOUND
                        .withDescription("Product with ID " + request.getProductId() + " was not found")
                        .asRuntimeException());
                return;
            }

            System.out.printf("[server] GetProduct(%d): %s%n", request.getProductId(), product.get().getName());
            responseObserver.onNext(product.get());
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Request interrupted").withCause(e).asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to get product: " + e.getMessage()).withCause(e).asRuntimeException());
        }
    }

    @Override
    public void getAvailableProducts(ProductListRequest request,
                                     StreamObserver<ProductListResponse> responseObserver) {
        try {
            List<Product> available = repository.findAvailable();
            System.out.printf("[server] GetAvailableProducts: returning %d products%n", available.size());
            ProductListResponse response = ProductListResponse.newBuilder()
                    .addAllProducts(available)
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to list products: " + e.getMessage()).withCause(e).asRuntimeException());
        }
    }

    @Override
    public void streamProducts(ProductListRequest request, StreamObserver<Product> responseObserver) {
        ServerCallStreamObserver<Product> serverObserver = (ServerCallStreamObserver<Product>) responseObserver;
        try {
            List<Product> available = repository.findAvailable();
            System.out.printf("[server] StreamProducts: streaming %d products%n", available.size());
            for (Product product : available) {
                if (serverObserver.isCancelled()) {
                    System.out.println("[server] StreamProducts: client cancelled the stream");
                    return;
                }
                System.out.printf("[server]   -> sending %d %s%n", product.getProductId(), product.getName());
                responseObserver.onNext(product);   // each product is a separate message
                Thread.sleep(STREAM_INTERVAL_MS);
            }
            responseObserver.onCompleted();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            responseObserver.onError(Status.CANCELLED
                    .withDescription("Stream interrupted").withCause(e).asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(Status.INTERNAL
                    .withDescription("Failed to stream products: " + e.getMessage()).withCause(e).asRuntimeException());
        }
    }
}

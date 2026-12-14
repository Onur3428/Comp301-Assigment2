package com.example.product.repository;

import com.example.product.Product;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory product repository.
 *
 * Contains eight products across the Electronics, Books, Home and Accessories
 * categories, including both available and unavailable products.
 * No database is used; the data lives only in memory while the server runs.
 */
public class ProductRepository {

    /** Products keyed by ID; LinkedHashMap keeps a stable insertion order. */
    private final Map<Integer, Product> products = new LinkedHashMap<>();

    public ProductRepository() {
        add(product(101, "Wireless Headphones", "Bluetooth over-ear headphones with noise cancelling",
                1499.90, true, "Electronics", 4.6f));
        add(product(102, "Smartphone X12", "6.5-inch smartphone with 128 GB storage",
                18999.00, true, "Electronics", 4.4f));
        add(product(103, "4K Monitor", "27-inch UHD IPS monitor",
                8499.50, false, "Electronics", 4.2f));
        add(product(201, "Clean Code", "A handbook of agile software craftsmanship",
                650.00, true, "Books", 4.8f));
        add(product(202, "Design Patterns", "Elements of reusable object-oriented software",
                720.00, false, "Books", 4.7f));
        add(product(301, "Coffee Maker", "Programmable drip coffee maker, 1.5 L",
                2299.00, true, "Home", 4.1f));
        add(product(302, "Desk Lamp", "LED desk lamp with adjustable brightness",
                549.99, true, "Home", 3.9f));
        add(product(401, "Leather Wallet", "Slim genuine leather wallet",
                399.00, false, "Accessories", 4.0f));
    }

    private static Product product(int id, String name, String description, double price,
                                   boolean available, String category, float rating) {
        return Product.newBuilder()
                .setProductId(id)
                .setName(name)
                .setDescription(description)
                .setPrice(price)
                .setAvailable(available)
                .setCategory(category)
                .setRating(rating)
                .build();
    }

    private void add(Product product) {
        products.put(product.getProductId(), product);
    }

    /** Finds a product by its ID; empty if no product has that ID. */
    public Optional<Product> findById(int productId) {
        return Optional.ofNullable(products.get(productId));
    }

    /** Returns all products (available and unavailable). */
    public List<Product> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(products.values()));
    }

    /** Returns only products whose available field is true. */
    public List<Product> findAvailable() {
        return products.values().stream()
                .filter(Product::getAvailable)
                .toList();
    }
}

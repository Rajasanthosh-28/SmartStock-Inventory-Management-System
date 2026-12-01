package com.inventory.service;

import com.inventory.model.Product;
import com.inventory.repository.ProductRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    public ProductService(
            ProductRepository productRepository,
            NotificationService notificationService) {

        this.productRepository = productRepository;
        this.notificationService = notificationService;
    }

    private boolean isLowStock(Product product) {

        int minimumStock = product.getMinimumStock() != null
                ? product.getMinimumStock()
                : 5;

        return product.getQuantity() <= minimumStock;
    }

    private void generateLowStockNotification(Product product) {

        String title = "Low Stock Alert";

        String message = product.getProductName()
                + " has only "
                + product.getQuantity()
                + " units remaining. Minimum stock level is "
                + product.getMinimumStock()
                + ".";

        notificationService.createNotification(
                title,
                message,
                "LOW_STOCK",
                product.getProductId().longValue()
        );
    }

    public Product addProduct(Product product) {

        Product savedProduct = productRepository.save(product);

        if (isLowStock(savedProduct)) {
            generateLowStockNotification(savedProduct);
        }

        return savedProduct;
    }

    public List<Product> getAllProducts() {

        return productRepository.findAll();
    }

    public Product getProductById(Integer id) {

        return productRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Product not found with ID: " + id
                        ));
    }

    public Product updateProduct(
            Integer id,
            Product updatedProduct) {

        Product existingProduct = getProductById(id);

        boolean wasLowStock = isLowStock(existingProduct);

        existingProduct.setProductName(updatedProduct.getProductName());
        existingProduct.setCategory(updatedProduct.getCategory());
        existingProduct.setPrice(updatedProduct.getPrice());
        existingProduct.setQuantity(updatedProduct.getQuantity());
        existingProduct.setMinimumStock(updatedProduct.getMinimumStock());
        existingProduct.setExpiryDate(updatedProduct.getExpiryDate());

        Product savedProduct = productRepository.save(existingProduct);

        boolean isNowLowStock = isLowStock(savedProduct);

        // Notify only when stock changes from normal to low
        if (!wasLowStock && isNowLowStock) {
            generateLowStockNotification(savedProduct);
        }

        return savedProduct;
    }

    public void deleteProduct(Integer id) {

        Product product = getProductById(id);

        productRepository.delete(product);
    }
}
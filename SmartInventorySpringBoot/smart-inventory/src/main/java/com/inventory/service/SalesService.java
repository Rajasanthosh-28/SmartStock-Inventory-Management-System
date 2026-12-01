package com.inventory.service;

import com.inventory.model.Sale;
import com.inventory.model.Product;

import com.inventory.repository.SalesRepository;
import com.inventory.repository.ProductRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SalesService {

    private final SalesRepository salesRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;
    private final DashboardUpdateService dashboardUpdateService;
    public SalesService(
        SalesRepository salesRepository,
        ProductRepository productRepository,
        NotificationService notificationService,
        DashboardUpdateService dashboardUpdateService) {

    this.salesRepository = salesRepository;
    this.productRepository = productRepository;
    this.notificationService = notificationService;
    this.dashboardUpdateService = dashboardUpdateService;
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
                + (product.getMinimumStock() != null
                    ? product.getMinimumStock()
                    : 5)
                + ".";

        notificationService.createNotification(
                title,
                message,
                "LOW_STOCK",
                product.getProductId().longValue()
        );
    }

    @Transactional
    public Sale addSale(Sale sale) {

        Product product = productRepository.findById(sale.getProductId())
                .orElseThrow(() ->
                        new RuntimeException("Product not found!"));

        if (sale.getQuantitySold() == null
                || sale.getQuantitySold() <= 0) {

            throw new RuntimeException("Invalid sale quantity!");
        }

        if (product.getQuantity() < sale.getQuantitySold()) {
            throw new RuntimeException("Insufficient stock!");
        }

        boolean wasLowStock = isLowStock(product);

        product.setQuantity(
                product.getQuantity() - sale.getQuantitySold()
        );

        productRepository.save(product);

        if (!wasLowStock && isLowStock(product)) {
            generateLowStockNotification(product);
        }

        sale.setProductName(product.getProductName());

        Sale savedSale = salesRepository.save(sale);

dashboardUpdateService.publishUpdateAfterCommit("SALE_ADDED");

return savedSale;
    }

    public List<Sale> getAllSales() {

        return salesRepository.findAll();
    }

    public Sale getSaleById(Integer id) {

        return salesRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Sale not found with ID: " + id
                        ));
    }

    @Transactional
    public Sale updateSale(Integer id, Sale updatedSale) {

        Sale existingSale = getSaleById(id);

        if (updatedSale.getQuantitySold() == null
                || updatedSale.getQuantitySold() <= 0) {

            throw new RuntimeException("Invalid sale quantity!");
        }

        Product oldProduct = productRepository.findById(
                existingSale.getProductId())
                .orElseThrow(() ->
                        new RuntimeException("Previous product not found!"));

        Product newProduct = productRepository.findById(
                updatedSale.getProductId())
                .orElseThrow(() ->
                        new RuntimeException("Updated product not found!"));

        boolean oldProductWasLow = isLowStock(oldProduct);

        boolean newProductWasLow = oldProduct.getProductId()
                .equals(newProduct.getProductId())
                ? oldProductWasLow
                : isLowStock(newProduct);

        oldProduct.setQuantity(
                oldProduct.getQuantity() + existingSale.getQuantitySold()
        );

        if (newProduct.getQuantity() < updatedSale.getQuantitySold()) {
            throw new RuntimeException("Insufficient stock!");
        }

        newProduct.setQuantity(
                newProduct.getQuantity() - updatedSale.getQuantitySold()
        );

        productRepository.save(oldProduct);

        if (!oldProduct.getProductId().equals(newProduct.getProductId())) {
            productRepository.save(newProduct);
        }

        if (!oldProductWasLow && isLowStock(oldProduct)) {
            generateLowStockNotification(oldProduct);
        }

        if (!oldProduct.getProductId().equals(newProduct.getProductId())
                && !newProductWasLow
                && isLowStock(newProduct)) {

            generateLowStockNotification(newProduct);
        }

        existingSale.setProductId(newProduct.getProductId());
        existingSale.setProductName(newProduct.getProductName());
        existingSale.setQuantitySold(updatedSale.getQuantitySold());
        existingSale.setTotalAmount(updatedSale.getTotalAmount());
        existingSale.setSaleDate(updatedSale.getSaleDate());

        Sale savedSale = salesRepository.save(existingSale);

dashboardUpdateService.publishUpdateAfterCommit("SALE_UPDATED");

return savedSale;
    }

    @Transactional
    public void deleteSale(Integer id) {

        Sale sale = getSaleById(id);

        Product product = productRepository.findById(
                sale.getProductId())
                .orElseThrow(() ->
                        new RuntimeException("Product not found!"));

        product.setQuantity(
                product.getQuantity() + sale.getQuantitySold()
        );

        productRepository.save(product);

        salesRepository.delete(sale);
        dashboardUpdateService.publishUpdateAfterCommit("SALE_DELETED");
    }
}
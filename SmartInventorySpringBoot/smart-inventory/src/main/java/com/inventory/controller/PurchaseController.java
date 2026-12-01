package com.inventory.controller;

import com.inventory.model.Purchase;
import com.inventory.service.PurchaseService;

import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/purchases")
@CrossOrigin(origins = "*")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @PostMapping
    public Purchase addPurchase(
            @Valid @RequestBody Purchase purchase) {

        return purchaseService.addPurchase(purchase);
    }

    @GetMapping
    public List<Purchase> getAllPurchases() {

        return purchaseService.getAllPurchases();
    }

    @GetMapping("/{id}")
    public Purchase getPurchaseById(
            @PathVariable Integer id) {

        return purchaseService.getPurchaseById(id);
    }

    @PutMapping("/{id}")
    public Purchase updatePurchase(
            @PathVariable Integer id,
            @Valid @RequestBody Purchase purchase) {

        return purchaseService.updatePurchase(id, purchase);
    }

    @DeleteMapping("/{id}")
    public String deletePurchase(
            @PathVariable Integer id) {

        purchaseService.deletePurchase(id);

        return "Purchase deleted successfully!";
    }
}

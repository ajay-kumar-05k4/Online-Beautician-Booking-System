package com.beautician.beautician_backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.beautician.beautician_backend.model.Billing;
import com.beautician.beautician_backend.service.BillingService;

@RestController
@RequestMapping("/billing")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    private String getRole(Authentication auth) {
        return auth.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .replace("ROLE_", "");
    }

    @PostMapping
    public ResponseEntity<Billing> addBill(
            @RequestBody Billing billing,
            Authentication auth) {

        return ResponseEntity.ok(
                billingService.addBill(
                        billing, auth.getName(), getRole(auth)));
    }

    @GetMapping
    public ResponseEntity<List<Billing>> getAllBills(
            Authentication auth) {

        return ResponseEntity.ok(
                billingService.getAllBills(
                        auth.getName(), getRole(auth)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getBillById(
            @PathVariable Long id,
            Authentication auth) {

        Billing billing = billingService.getBillById(
                id, auth.getName(), getRole(auth));

        if (billing == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(billing);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateBill(
            @PathVariable Long id,
            @RequestBody Billing billing,
            Authentication auth) {

        Billing updatedBilling = billingService.updateBill(
                id, billing, auth.getName(), getRole(auth));

        if (updatedBilling == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(updatedBilling);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteBill(
            @PathVariable Long id,
            Authentication auth) {

        billingService.deleteBill(id, getRole(auth));

        return ResponseEntity.ok("Bill deleted successfully");
    }
}
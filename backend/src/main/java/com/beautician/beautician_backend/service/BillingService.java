package com.beautician.beautician_backend.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.beautician.beautician_backend.model.Billing;
import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.repository.BillingRepository;
import com.beautician.beautician_backend.repository.BeauticianRepository;

@Service
public class BillingService {

    private final BillingRepository billingRepository;
    private final BeauticianRepository beauticianRepository;

    public BillingService(
            BillingRepository billingRepository,
            BeauticianRepository beauticianRepository) {
        this.billingRepository = billingRepository;
        this.beauticianRepository = beauticianRepository;
    }

    public Billing addBill(Billing billing, String email, String role) {

        if (role.equals("BEAUTICIAN")) {
            Beautician beautician = beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Beautician not found");
            }

            billing.setBeauticianName(beautician.getName());

        } else if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (billing.getPaymentStatus() == null ||
                billing.getPaymentStatus().isBlank()) {
            billing.setPaymentStatus("PENDING");
        }

        return billingRepository.save(billing);
    }

    public List<Billing> getAllBills(String email, String role) {

        if (role.equals("ADMIN")) {
            return billingRepository.findAll();
        }

        if (role.equals("CLIENT")) {
            return billingRepository.findByClientEmail(email);
        }

        if (role.equals("BEAUTICIAN")) {
            Beautician beautician = beauticianRepository.findByEmail(email);

            if (beautician == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }

            return billingRepository.findByBeauticianName(beautician.getName());
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    public Billing getBillById(Long id, String email, String role) {

        Billing billing = billingRepository.findById(id).orElse(null);

        if (billing == null) {
            return null;
        }

        checkAccess(billing, email, role);
        return billing;
    }

    public Billing updateBill(
            Long id, Billing updatedBilling, String email, String role) {

        Billing billing = billingRepository.findById(id).orElse(null);

        if (billing == null) {
            return null;
        }

        checkBeauticianAccess(billing, email, role);

        billing.setAmount(updatedBilling.getAmount());
        billing.setPaymentMethod(updatedBilling.getPaymentMethod());
        billing.setPaymentStatus(updatedBilling.getPaymentStatus());
        billing.setPaymentDate(updatedBilling.getPaymentDate());

        return billingRepository.save(billing);
    }

    public void deleteBill(Long id, String role) {

        if (!role.equals("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (!billingRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        billingRepository.deleteById(id);
    }

    private void checkAccess(Billing billing, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("CLIENT") &&
                billing.getClientEmail().equals(email)) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {
            Beautician beautician = beauticianRepository.findByEmail(email);

            if (beautician != null &&
                    billing.getBeauticianName().equals(beautician.getName())) {
                return;
            }
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private void checkBeauticianAccess(
            Billing billing, String email, String role) {

        if (role.equals("ADMIN")) {
            return;
        }

        if (role.equals("BEAUTICIAN")) {
            checkAccess(billing, email, role);
            return;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
package com.beautician.beautician_backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.beautician.beautician_backend.model.Beautician;
import com.beautician.beautician_backend.repository.BeauticianRepository;

@Service
public class BeauticianService {

    private final BeauticianRepository beauticianRepository;

    public BeauticianService(BeauticianRepository beauticianRepository) {
        this.beauticianRepository = beauticianRepository;
    }

    // Add beautician
    public Beautician addBeautician(Beautician beautician) {
        return beauticianRepository.save(beautician);
    }

    // Get all beauticians
    public List<Beautician> getAllBeauticians() {
        return beauticianRepository.findAll();
    }

    // Get beautician by ID
    public Beautician getBeauticianById(Long id) {
        return beauticianRepository.findById(id).orElse(null);
    }

    // Delete beautician
    public void deleteBeautician(Long id) {
        beauticianRepository.deleteById(id);
    }
}
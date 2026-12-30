package com.beautician.beautician_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.beautician.beautician_backend.model.Beautician;

public interface BeauticianRepository extends JpaRepository<Beautician, Long> {

    Beautician findByEmail(String email);

}
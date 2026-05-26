package com.senac.Shadowhunters.repository;

import com.senac.Shadowhunters.model.ApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    Optional<ApiKey> findByChaveAndAtivaTrue(String chave);

    boolean existsByChaveAndAtivaTrue(String chave);
}

package com.backendestagio.Obras.repository;

import com.backendestagio.Obras.model.Obra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ObraRepository extends JpaRepository<Obra, Long>
{
    boolean existsByClienteId(Long clienteId);

    // Obras onde o usuário é o cliente responsável — usado para escopar a
    // listagem quando quem consulta não é admin.
    List<Obra> findByClienteId(Long clienteId);
}
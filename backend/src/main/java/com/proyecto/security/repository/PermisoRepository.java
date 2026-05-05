package com.proyecto.security.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.proyecto.security.model.Permiso;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {
}
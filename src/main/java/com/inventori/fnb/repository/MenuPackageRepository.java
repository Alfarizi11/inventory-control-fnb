package com.inventori.fnb.repository;

import com.inventori.fnb.entity.MenuPackage;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MenuPackageRepository extends JpaRepository<MenuPackage, Long> {
    @EntityGraph(attributePaths = {"components", "components.item"})
    List<MenuPackage> findAllByActiveTrueOrderByNameAsc();
}

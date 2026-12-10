package com.inventori.fnb.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "menu_packages")
public class MenuPackage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 100)
    private String name;
    @Column(nullable = false)
    private boolean active = true;
    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PackageComponent> components = new ArrayList<>();

    protected MenuPackage() {}
    public MenuPackage(String name) { this.name = name; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public boolean isActive() { return active; }
    public List<PackageComponent> getComponents() { return components; }
    public void setName(String name) { this.name = name; }
    public void clearComponents() { components.clear(); }
    public void addComponent(PackageComponent component) { components.add(component); component.setRecipe(this); }
    public void deactivate() { this.active = false; }
}

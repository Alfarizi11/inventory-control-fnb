package com.inventori.fnb.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "suppliers")
public class Supplier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 80)
    private String name;
    @Column(name = "contact_name", length = 100)
    private String contactName;
    @Column(length = 40)
    private String phone;
    @Column(length = 160)
    private String email;
    @Column(name = "lead_time_days", nullable = false)
    private int leadTimeDays;
    @Column(nullable = false)
    private boolean active = true;

    protected Supplier() {}
    public Supplier(String name, String contactName, String phone, String email, int leadTimeDays) {
        this.name = name; this.contactName = contactName; this.phone = phone; this.email = email; this.leadTimeDays = leadTimeDays;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getContactName() { return contactName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public int getLeadTimeDays() { return leadTimeDays; }
    public boolean isActive() { return active; }
    public void update(String name, String contactName, String phone, String email, int leadTimeDays) {
        this.name = name; this.contactName = contactName; this.phone = phone; this.email = email; this.leadTimeDays = leadTimeDays;
    }
    public void deactivate() { this.active = false; }
}

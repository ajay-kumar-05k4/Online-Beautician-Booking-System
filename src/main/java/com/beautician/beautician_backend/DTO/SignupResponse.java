package com.beautician.beautician_backend.DTO;

public class SignupResponse {
     private Long id;
    private String username;
    private String email;
    private String mobileNumber;
    private String role;
    private boolean active;
    public SignupResponse(Long id, String username, String email,
                          String mobileNumber, String role, boolean active) {
        this.id = id;
        this.username = username;
        this.email = email;
        this.mobileNumber = mobileNumber;
        this.role = role;
        this.active = active;
    }
    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}

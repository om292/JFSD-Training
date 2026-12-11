package com.example.workflow.model;

import com.example.workflow.enums.Role;

public class UserSnapshot {
    private String userId;
    private String username;
    private String fullName;
    private String department;
    private Role role;

    public UserSnapshot() {
    }

    public UserSnapshot(String userId, String username, String fullName, String department, Role role) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.department = department;
        this.role = role;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}

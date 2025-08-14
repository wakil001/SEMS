package com.wsk.SEMS.Service;

import com.wsk.SEMS.Model.Role;
import com.wsk.SEMS.Repo.RoleRepo;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    private final RoleRepo roleRepo;

    public RoleService(RoleRepo roleRepo) {
        this.roleRepo = roleRepo;
    }

    @Transactional
    public Role findOrCreateRole(String roleName) {
        return roleRepo.findByName(roleName)
                .orElseGet(() -> {
                    Role role = new Role();
                    role.setName(roleName);
                    try {
                        return roleRepo.save(role);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create role", e);
                    }
                });
    }
}
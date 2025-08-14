package com.wsk.SEMS.Repo;

import com.wsk.SEMS.Model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepo extends JpaRepository<Role,Integer> {
    Optional<Role> findByName(String roleName);
}

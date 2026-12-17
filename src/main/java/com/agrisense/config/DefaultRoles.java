package com.agrisense.config;

import com.agrisense.user.entity.Role;
import com.agrisense.user.enums.RoleName;
import com.agrisense.user.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
@RequiredArgsConstructor
public class DefaultRoles implements CommandLineRunner {
    private final RoleRepository roles;

    @Override
    @Transactional
    public void run(String... args) {
        createIfMissing(RoleName.ADMIN, "Administrator");
        createIfMissing(RoleName.FARMER, "Farmer");
    }

    private void createIfMissing(RoleName name, String description) {
        if (roles.findByName(name).isEmpty()) {
            roles.save(new Role(name, description));
        }
    }
}

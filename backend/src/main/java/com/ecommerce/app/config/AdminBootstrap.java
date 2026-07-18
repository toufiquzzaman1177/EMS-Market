package com.ecommerce.app.config;

import com.ecommerce.app.entity.Role;
import com.ecommerce.app.entity.User;
import com.ecommerce.app.repository.RoleRepository;
import com.ecommerce.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String adminEmail = System.getenv().getOrDefault("ADMIN_EMAIL", "admin@zaman.com");
        String adminPassword = System.getenv().getOrDefault("ADMIN_PASSWORD", "Admin@1234");

        Role userRole = roleRepository.findAllByRoleName("ROLE_USER").stream().findFirst()
                .orElseGet(() -> roleRepository.save(Role.builder().roleName("ROLE_USER").build()));

        Role adminRole = roleRepository.findAllByRoleName("ROLE_ADMIN").stream().findFirst()
                .orElseGet(() -> roleRepository.save(Role.builder().roleName("ROLE_ADMIN").build()));

        if (userRepository.findByEmail(adminEmail).isEmpty()) {
            Set<Role> roles = new HashSet<>();
            roles.add(userRole);
            roles.add(adminRole);

            User admin = User.builder()
                    .firstName("System")
                    .lastName("Admin")
                    .email(adminEmail)
                    .mobileNumber("01700000000")
                    .password(passwordEncoder.encode(adminPassword))
                    .roles(roles)
                    .build();

            userRepository.save(admin);
        }
    }
}

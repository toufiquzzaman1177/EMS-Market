package com.ecommerce.app.service;

import com.ecommerce.app.config.CustomUserDetails;
import com.ecommerce.app.config.JwtUtils;
import com.ecommerce.app.dto.UserDto;
import com.ecommerce.app.dto.JwtResponse;
import com.ecommerce.app.dto.LoginRequest;
import com.ecommerce.app.dto.RegisterRequest;
import com.ecommerce.app.entity.Role;
import com.ecommerce.app.entity.User;
import com.ecommerce.app.exception.ApiException;
import com.ecommerce.app.repository.RoleRepository;
import com.ecommerce.app.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;

    @Transactional
    public JwtResponse register(RegisterRequest request) {
        User user = createUser(request, false);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(user.getEmail());
        loginRequest.setPassword(request.getPassword());
        return login(loginRequest);
    }

    @Transactional
    public UserDto registerAdmin(RegisterRequest request) {
        User user = createUser(request, true);
        return UserDto.builder()
                .userId(user.getUserId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .mobileNumber(user.getMobileNumber())
                .build();
    }

    private User createUser(RegisterRequest request, boolean allowElevatedRole) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ApiException("Email already registered!");
        }

        Role userRole = roleRepository.findAllByRoleName("ROLE_USER").stream().findFirst()
                .orElseGet(() -> roleRepository.save(Role.builder().roleName("ROLE_USER").build()));

        Set<Role> roles = new HashSet<>();
        roles.add(userRole);

        String requestedRole = request.getRole();
        if (allowElevatedRole && requestedRole != null && !requestedRole.isBlank()) {
            String normalizedRole = requestedRole.trim().toUpperCase(Locale.ROOT);
            if ("ROLE_ADMIN".equals(normalizedRole)) {
                Role adminRole = roleRepository.findAllByRoleName("ROLE_ADMIN").stream().findFirst()
                        .orElseGet(() -> roleRepository.save(Role.builder().roleName("ROLE_ADMIN").build()));
                roles.add(adminRole);
            } else if ("ROLE_SELLER".equals(normalizedRole)) {
                Role sellerRole = roleRepository.findAllByRoleName("ROLE_SELLER").stream().findFirst()
                        .orElseGet(() -> roleRepository.save(Role.builder().roleName("ROLE_SELLER").build()));
                roles.add(sellerRole);
            }
        }

        String mobileNumber = request.getMobileNumber();
        if (mobileNumber != null && mobileNumber.length() > 15) {
            mobileNumber = mobileNumber.substring(0, 15);
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .mobileNumber(mobileNumber)
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(roles)
                .build();

        return userRepository.save(user);
    }

    public JwtResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        String token = jwtUtils.generateToken(userDetails);

        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return new JwtResponse(token, userDetails.getUserId(), userDetails.getEmail(),
                userDetails.getFirstName(), userDetails.getLastName(), roles);
    }
}

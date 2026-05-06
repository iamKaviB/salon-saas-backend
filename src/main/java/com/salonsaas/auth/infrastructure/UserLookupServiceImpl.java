package com.salonsaas.auth.infrastructure;

import com.salonsaas.auth.api.dto.UserResponse;
import com.salonsaas.auth.application.UserLookupService;
import com.salonsaas.auth.domain.User;
import com.salonsaas.shared.exception.NotFoundException;
import com.salonsaas.shared.exception.TenantMismatchException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserLookupServiceImpl implements UserLookupService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserResponse findById(UUID userId, UUID tenantId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User", userId));
        if (!user.getTenantId().equals(tenantId)) {
            throw new TenantMismatchException();
        }
        return new UserResponse(user.getId(), user.getTenantId(), user.getEmail(),
                user.getFirstName(), user.getLastName(), user.getUserType().name(),
                user.isEmailVerified(), user.getLastLoginAt(), user.getCreatedAt());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(UUID tenantId, String email) {
        return userRepository.existsByTenantIdAndEmail(tenantId, email);
    }
}

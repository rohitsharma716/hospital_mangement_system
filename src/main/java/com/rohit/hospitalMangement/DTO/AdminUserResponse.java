package com.rohit.hospitalMangement.DTO;

import com.rohit.hospitalMangement.Entity.type.ProviderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponse {

    private Long id;
    private String username;
    private String role;
    private ProviderType providerType;
    private boolean enabled;
}

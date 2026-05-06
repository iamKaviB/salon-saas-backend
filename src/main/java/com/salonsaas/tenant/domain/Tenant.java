package com.salonsaas.tenant.domain;

import com.salonsaas.shared.audit.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "tenants", schema = "tenant_schema")
@Getter
public class Tenant extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String subdomain;

    @Column(name = "custom_domain")
    private String customDomain;

    @Column(name = "business_name", nullable = false)
    private String businessName;

    @Enumerated(EnumType.STRING)
    @Column(name = "plan_tier", nullable = false)
    private PlanTier planTier = PlanTier.STARTER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TenantStatus status = TenantStatus.ACTIVE;

    @Column(nullable = false)
    private String timezone = "UTC";

    @Column(nullable = false)
    private String currency = "USD";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> settings = Map.of();

    protected Tenant() {}

    public static Tenant create(String subdomain, String businessName) {
        Tenant t = new Tenant();
        t.subdomain = subdomain;
        t.businessName = businessName;
        return t;
    }

    public void updateSettings(String businessName, String timezone, String currency,
                               Map<String, Object> settings) {
        if (businessName != null) this.businessName = businessName;
        if (timezone != null) this.timezone = timezone;
        if (currency != null) this.currency = currency;
        if (settings != null) this.settings = settings;
    }
}

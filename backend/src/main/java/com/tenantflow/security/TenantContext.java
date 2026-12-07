package com.tenantflow.security;

import com.tenantflow.entity.Role;

public final class TenantContext {
    public record Identity(long tenantId, long userId, String name, Role role) {}
    private static final ThreadLocal<Identity> CURRENT = new ThreadLocal<>();

    private TenantContext() {}
    public static void set(Identity identity) { CURRENT.set(identity); }
    public static void clear() { CURRENT.remove(); }
    public static Identity identity() { return CURRENT.get(); }
    public static long getTenantId() { return identity().tenantId(); }
    public static long getUserId() { return identity().userId(); }
}

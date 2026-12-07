package com.tenantflow;

public final class TenantContext {
    record Identity(long tenantId, long userId, String name, Role role) {}
    private static final ThreadLocal<Identity> CURRENT = new ThreadLocal<>();

    private TenantContext() {}
    static void set(Identity identity) { CURRENT.set(identity); }
    static void clear() { CURRENT.remove(); }
    static Identity identity() { return CURRENT.get(); }
    public static long getTenantId() { return identity().tenantId(); }
    public static long getUserId() { return identity().userId(); }
}

package com.uxplima.teleportbow.domain;

public enum FilterMode {
    ALLOW,

    DENY;

    public boolean permits(boolean listed) {
        return this == ALLOW ? listed : !listed;
    }
}

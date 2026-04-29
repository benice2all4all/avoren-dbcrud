package com.avoren.metadata.api;

import java.util.List;

import com.avoren.metadata.ConnectionReference;

public record ConnectionPageData(
    boolean canManageConnections,
    List<ConnectionDriverDescriptor> drivers,
    List<ConnectionReference> connections
) {
}

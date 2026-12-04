package com.chemchain.api.rest.dto;

/**
 * Request payload for resolving an open integrity alert.
 */
public class ResolveAlertRequest {

    private String resolvedBy;

    public ResolveAlertRequest() {
    }

    public String getResolvedBy() {
        return resolvedBy;
    }

    public void setResolvedBy(String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }
}

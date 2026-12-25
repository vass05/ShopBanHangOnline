package com.helishop.core.modules.user.dto;

public record Storefront(Long id, String shopName, String description, String logoUrl, String bannerUrl, boolean paused) {}

package com.helishop.core.modules.user.service;

import com.helishop.core.common.constants.ShopStatus;
import com.helishop.core.common.constants.UserRole;
import com.helishop.core.common.constants.UserStatus;
import com.helishop.core.common.exception.AppException;
import com.helishop.core.common.exception.ErrorCode;
import com.helishop.core.modules.user.dto.OpenShopRequest;
import com.helishop.core.modules.user.dto.ShopResponse;
import com.helishop.core.modules.user.dto.ShopSettings;
import com.helishop.core.modules.user.dto.Storefront;
import com.helishop.core.modules.product.repository.ProductRepository;
import com.helishop.core.modules.product.service.ProductStockChanged;
import com.helishop.core.modules.media.service.SellerImages;
import com.helishop.core.modules.user.entity.Shop;
import com.helishop.core.modules.user.entity.User;
import com.helishop.core.modules.user.repository.ShopRepository;
import com.helishop.core.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor @Slf4j
public class ShopService {
    private final ShopRepository shops;
    private final UserRepository users;
    private final ProductRepository products;
    private final org.springframework.context.ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public Storefront storefront(Long id) {
        Shop s = shops.findById(id).filter(shop -> shop.getStatus() == ShopStatus.ACTIVE
                && shop.getOwner().getRole() == UserRole.ROLE_SELLER && shop.getOwner().getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Gian hàng không hoạt động"));
        return new Storefront(id, s.getShopName(), s.getDescription(), s.getLogoUrl(), s.getBannerUrl(), s.isPaused());
    }

    @Transactional
    public ShopResponse update(Long ownerId, ShopSettings request) {
        requireSeller(users.findByIdWithLock(ownerId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED)));
        Shop shop = shops.findByOwnerId(ownerId).orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
        if (shop.getStatus() != ShopStatus.ACTIVE) throw new AppException(ErrorCode.UNAUTHORIZED);
        if (request.revision() != shop.getRevision()) {
            throw new AppException(ErrorCode.OPTIMISTIC_LOCK_CONFLICT, "Gian hàng đã thay đổi. Vui lòng tải lại trước khi sửa");
        }
        String name = request.shopName().strip();
        if (name.length() < 3) throw new AppException(ErrorCode.INVALID_REQUEST, "Tên gian hàng cần ít nhất 3 ký tự");
        if (!name.equalsIgnoreCase(shop.getShopName()) && shops.existsByShopNameIgnoreCase(name)) {
            throw new AppException(ErrorCode.SHOP_NAME_TAKEN);
        }
        boolean refresh = !name.equals(shop.getShopName()) || shop.isPaused() != request.paused();
        shop.setShopName(name);
        shop.setDescription(clean(request.description()));
        shop.setLogoUrl(SellerImages.url(request.logoUrl()));
        shop.setBannerUrl(SellerImages.url(request.bannerUrl()));
        shop.setPickupAddress(clean(request.pickupAddress()));
        shop.setReturnAddress(clean(request.returnAddress()));
        shop.setPaused(request.paused());
        shop.setRevision(shop.getRevision() + 1);
        try { shops.saveAndFlush(shop); }
        catch (DataIntegrityViolationException ex) { throw new AppException(ErrorCode.SHOP_NAME_TAKEN); }
        if (refresh) events.publishEvent(new ProductStockChanged(products.idsForShop(shop.getId())));
        return response(shop);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    @Transactional(readOnly = true)
    public ShopResponse mine(Long ownerId) {
        requireSeller(users.findById(ownerId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED)));
        return shops.findByOwnerId(ownerId).map(this::response).orElse(null);
    }

    @Transactional
    public ShopResponse open(Long ownerId, OpenShopRequest request) {
        // Serialize creation for the same account; the unique owner constraint is the final safeguard.
        User owner = users.findByIdWithLock(ownerId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        requireSeller(owner);
        if (shops.findByOwnerId(ownerId).isPresent()) throw new AppException(ErrorCode.SHOP_ALREADY_EXISTS);
        String name = request.getShopName() == null ? "" : request.getShopName().strip();
        String description = request.getDescription() == null ? null : request.getDescription().strip();
        if (name.length() < 3 || name.length() > 150 || (description != null && description.length() > 2000)) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Tên gian hàng cần từ 3 đến 150 ký tự; mô tả tối đa 2000 ký tự");
        }
        if (shops.existsByShopNameIgnoreCase(name)) throw new AppException(ErrorCode.SHOP_NAME_TAKEN);
        Shop shop = Shop.builder().owner(owner).shopName(name).description(description)
                .status(ShopStatus.ACTIVE).build();
        try {
            // A concurrent account can claim the same name after the lookup; let the database arbitrate.
            return response(shops.saveAndFlush(shop));
        } catch (DataIntegrityViolationException exception) {
            log.info("Shop name constraint prevented a conflicting creation for owner {}", ownerId);
            throw new AppException(ErrorCode.SHOP_NAME_TAKEN);
        }
    }

    private void requireSeller(User user) {
        if (user.getRole() != UserRole.ROLE_SELLER || user.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Chỉ tài khoản người bán đang hoạt động được mở gian hàng");
        }
    }

    private ShopResponse response(Shop shop) {
        return ShopResponse.builder().id(shop.getId()).ownerId(shop.getOwner().getId())
                .shopName(shop.getShopName()).description(shop.getDescription()).logoUrl(shop.getLogoUrl())
                .pickupAddress(shop.getPickupAddress()).returnAddress(shop.getReturnAddress())
                .paused(shop.isPaused()).revision(shop.getRevision())
                .bannerUrl(shop.getBannerUrl()).status(shop.getStatus()).createdAt(shop.getCreatedAt()).build();
    }
}

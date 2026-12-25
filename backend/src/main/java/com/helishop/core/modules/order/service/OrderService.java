package com.helishop.core.modules.order.service;

import com.helishop.core.common.constants.OrderStatus;
import com.helishop.core.common.constants.PaymentStatus;
import com.helishop.core.common.exception.AppException;
import com.helishop.core.common.exception.ErrorCode;
import com.helishop.core.common.exception.InsufficientStockException;
import com.helishop.core.common.exception.ResourceNotFoundException;
import com.helishop.core.modules.order.dto.CheckoutRequest;
import com.helishop.core.modules.order.dto.OrderResponse;
import com.helishop.core.modules.order.entity.Order;
import com.helishop.core.modules.order.entity.OrderItem;
import com.helishop.core.modules.order.repository.OrderRepository;
import com.helishop.core.modules.product.entity.Product;
import com.helishop.core.modules.product.entity.ProductSku;
import com.helishop.core.modules.product.repository.ProductRepository;
import com.helishop.core.modules.product.repository.ProductSkuRepository;
import com.helishop.core.modules.user.entity.User;
import com.helishop.core.modules.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final com.helishop.core.modules.product.repository.StockMovementRepository ledger;
    private final OrderRepository orderRepository;
    private final ProductSkuRepository productSkuRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    /**
     * Tiến hành đặt hàng với Khóa bi quan (PESSIMISTIC_WRITE) chống âm kho
     */
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public OrderResponse checkout(Long customerId, CheckoutRequest request) {
        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (customer.getStatus() != com.helishop.core.common.constants.UserStatus.ACTIVE) throw new AppException(ErrorCode.UNAUTHORIZED);
        BigDecimal fee = CheckoutPolicy.shippingFee(request.getPaymentMethod(), "standard");
        // Keep the legacy checkout compatible with seller SKU edits and batch checkout.
        var lockedSkus = new java.util.TreeMap<Long, ProductSku>();
        for (var item : request.getItems()) {
            if (item.getSkuId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "Số lượng mua phải lớn hơn 0");
            }
        }
        for (Long skuId : request.getItems().stream().map(CheckoutRequest.ItemRequest::getSkuId).distinct().sorted().toList()) {
            lockedSkus.put(skuId, productSkuRepository.findByIdWithLock(skuId)
                    .orElseThrow(() -> new ResourceNotFoundException("SKU", "id", skuId)));
        }
        var lockedProducts = new java.util.TreeMap<Long, Product>();
        lockedSkus.values().stream().filter(sku -> sku.getProduct() != null).map(sku -> sku.getProduct().getId()).distinct().sorted()
                .forEach(id -> lockedProducts.put(id, productRepository.findByIdWithLock(id).orElse(null)));

        CheckoutPolicy.requireSellable(lockedSkus.values(), userRepository, true);
        String orderCode = "ORD-" + UUID.randomUUID().toString().toUpperCase(java.util.Locale.ROOT);
        BigDecimal totalAmount = BigDecimal.ZERO;

        List<OrderItem> orderItems = new ArrayList<>();
        Order order = Order.builder()
                .orderCode(orderCode)
                .customer(customer)
                .orderStatus(OrderStatus.PENDING)
                .paymentStatus(PaymentStatus.UNPAID)
                .paymentMethod(request.getPaymentMethod())
                .shippingAddressSnapshot(request.getShippingAddressSnapshot())
                .note(request.getNote())
                .discountAmount(BigDecimal.ZERO)
                .shippingMethod("standard").shippingFee(fee)
                .paymentExpiresAt(OrderPaymentPolicy.deadline(request.getPaymentMethod()))
                .build();

        for (CheckoutRequest.ItemRequest itemReq : request.getItems()) {
            if (itemReq.getQuantity() == null || itemReq.getQuantity() <= 0) {
                throw new AppException(ErrorCode.INVALID_REQUEST, "Số lượng mua phải lớn hơn 0");
            }
            // Khóa bi quan trên SKU: Các request đồng thời cạnh tranh sẽ xếp hàng chờ
            ProductSku sku = lockedSkus.get(itemReq.getSkuId());

            if (sku.getProduct() != null && sku.getProduct().getShop() != null) {
                var shop = sku.getProduct().getShop();
                if (request.getShopId() != null && !request.getShopId().equals(shop.getId())) {
                    throw new AppException(ErrorCode.INVALID_REQUEST, "SKU không thuộc gian hàng đã chọn");
                }
                if (order.getShop() != null && !order.getShop().getId().equals(shop.getId())) {
                    throw new AppException(ErrorCode.INVALID_REQUEST, "Vui lòng dùng checkout-batch khi mua nhiều shop");
                }
                order.setShop(shop);
            }

            if (sku.getStockQuantity() < itemReq.getQuantity()) {
                throw new InsufficientStockException(sku.getSkuCode(), itemReq.getQuantity(), sku.getStockQuantity());
            }

            // Trừ tồn kho SKU
            sku.setStockQuantity(sku.getStockQuantity() - itemReq.getQuantity());
            productSkuRepository.save(sku);
            ledger.record(sku, -itemReq.getQuantity(), "ORDER", orderCode);

            // Đồng bộ trừ tồn kho Product (nếu có quản lý)
            if (sku.getProduct() != null) {
                Product product = lockedProducts.get(sku.getProduct().getId());
                if (product != null && product.getStockQuantity() != null && product.getStockQuantity() > 0) {
                    product.setStockQuantity(Math.max(0, product.getStockQuantity() - itemReq.getQuantity()));
                    productRepository.save(product);
                }
            }

            BigDecimal subtotal = sku.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()));
            totalAmount = totalAmount.add(subtotal);

            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .productSku(sku)
                    .quantity(itemReq.getQuantity())
                    .priceAtPurchase(sku.getPrice())
                    .productNameSnapshot(sku.getProduct() != null ? sku.getProduct().getName() : sku.getSkuCode())
                    .skuVariantSnapshot(sku.getSkuAttributes())
                    .subtotal(subtotal)
                    .build();

            orderItems.add(orderItem);
        }

        order.setTotalAmount(totalAmount);
        order.setFinalAmount(totalAmount.add(fee));
        order.setItems(orderItems);

        Order savedOrder = orderRepository.save(order);
        log.info("Đặt hàng thành công orderCode='{}', tổng tiền={}", savedOrder.getOrderCode(), savedOrder.getFinalAmount());
        return mapToResponse(savedOrder);
    }

    /**
     * Alias method theo đặc tả Sprint 5: checkoutOrder
     */
    @Transactional
    public OrderResponse checkoutOrder(Long customerId, CheckoutRequest request) {
        return checkout(customerId, request);
    }

    /**
     * Cập nhật trạng thái đơn hàng. Nếu đơn bị HỦY hoặc TRẢ HÀNG thì tự động hoàn kho.
     */
    @Transactional
    public OrderResponse updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", orderId));

        if (order.getOrderStatus() == newStatus) {
            return mapToResponse(order);
        }

        // Hoàn kho nếu chuyển sang trạng thái CANCELLED hoặc RETURNED từ trạng thái chưa hủy
        boolean isRollingBack = (newStatus == OrderStatus.CANCELLED || newStatus == OrderStatus.RETURNED)
                && order.getOrderStatus() != OrderStatus.CANCELLED
                && order.getOrderStatus() != OrderStatus.RETURNED;

        if (isRollingBack) {
            // Match batch checkout's lock order: all SKU rows, then all product rows.
            java.util.Map<Long, ProductSku> lockedSkus = new java.util.TreeMap<>();
            order.getItems().stream().filter(item -> item.getProductSku() != null)
                    .map(item -> item.getProductSku().getId()).distinct().sorted().forEach(skuId ->
                    productSkuRepository.findByIdWithLock(skuId).ifPresent(sku -> lockedSkus.put(skuId, sku)));
            java.util.Map<Long, Product> lockedProducts = new java.util.TreeMap<>();
            lockedSkus.values().stream().filter(sku -> sku.getProduct() != null).map(sku -> sku.getProduct().getId())
                    .distinct().sorted().forEach(productId -> productRepository.findByIdWithLock(productId)
                    .ifPresent(product -> lockedProducts.put(productId, product)));
            for (OrderItem item : order.getItems()) {
                if (item.getProductSku() != null) {
                    ProductSku sku = lockedSkus.get(item.getProductSku().getId());
                    if (sku != null) {
                        sku.setStockQuantity(sku.getStockQuantity() + item.getQuantity());
                        productSkuRepository.save(sku);
                        ledger.record(sku, item.getQuantity(), newStatus.name(), order.getOrderCode());

                        if (sku.getProduct() != null) {
                            Product product = lockedProducts.get(sku.getProduct().getId());
                            if (!sku.isPaused() && product != null && product.getStockQuantity() != null) {
                                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                                productRepository.save(product);
                            }
                        }
                    }
                }
            }
            log.info("Đã hoàn kho thành công cho đơn hàng #{}", order.getId());
        }

        order.setOrderStatus(newStatus);
        Order savedOrder = orderRepository.save(order);
        return mapToResponse(savedOrder);
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order", "id", id));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getByOrderCode(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Đơn hàng không tồn tại"));
        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getByCustomerId(Long customerId) {
        return orderRepository.findByCustomerId(customerId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    OrderResponse mapToResponse(Order order) {
        List<OrderResponse.ItemResponse> itemResponses = order.getItems().stream()
                .map(item -> OrderResponse.ItemResponse.builder()
                        .id(item.getId())
                        .skuId(item.getProductSku() != null ? item.getProductSku().getId() : null)
                        .productId(item.getProductSku() != null && item.getProductSku().getProduct() != null ? item.getProductSku().getProduct().getId() : null)
                        .skuCode(item.getProductSku() != null ? item.getProductSku().getSkuCode() : null)
                        .imageUrl(item.getProductSku() != null && item.getProductSku().getProduct() != null
                                ? (item.getProductSku().getSkuImageUrl() != null ? item.getProductSku().getSkuImageUrl() : item.getProductSku().getProduct().getMainImageUrl()) : null)
                        .productNameSnapshot(item.getProductNameSnapshot())
                        .skuVariantSnapshot(item.getSkuVariantSnapshot())
                        .quantity(item.getQuantity())
                        .priceAtPurchase(item.getPriceAtPurchase())
                        .subtotal(item.getSubtotal())
                        .build())
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .customerId(order.getCustomer() != null ? order.getCustomer().getId() : null)
                .customerName(order.getCustomer() != null ? order.getCustomer().getFullName() : null)
                .shopId(order.getShop() != null ? order.getShop().getId() : null)
                .shopName(order.getShop() != null ? order.getShop().getShopName() : null)
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .shippingFee(order.getShippingFee())
                .finalAmount(order.getFinalAmount())
                .orderStatus(order.getOrderStatus())
                .paymentStatus(order.getPaymentStatus())
                .paymentMethod(order.getPaymentMethod())
                .shippingMethod(order.getShippingMethod())
                .paymentExpiresAt(OrderPaymentPolicy.expiresAt(order))
                .canCancel(OrderPaymentPolicy.canCancel(order)).canPay(OrderPaymentPolicy.canPay(order))
                .shippingAddressSnapshot(order.getShippingAddressSnapshot())
                .note(order.getNote())
                .createdAt(order.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}

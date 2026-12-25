package com.helishop.core.modules.dashboard.repository;

import com.helishop.core.modules.dashboard.dto.SalesDashboard.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class DashboardRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public record Bucket(LocalDate date, String status, long orders, long paidOrders, BigDecimal paidAmount) {}
    public record Scope(Long shopId, LocalDate start, LocalDate endExclusive) {
        Map<String, Object> params() {
            Map<String, Object> values = new HashMap<>();
            values.put("shopId", shopId);
            values.put("start", start.atStartOfDay());
            values.put("end", endExclusive.atStartOfDay());
            return values;
        }
        String orders() { return shopId == null ? "" : " AND o.shop_id = :shopId "; }
        String products() { return shopId == null ? "" : " AND p.shop_id = :shopId "; }
    }

    // Keep order totals separate from item joins so multi-SKU orders contribute once.
    public List<Bucket> buckets(Scope scope) {
        return jdbc.query("""
                SELECT cast(o.created_at as date) day_key, o.order_status, count(*) order_count,
                       sum(case when o.payment_status='PAID' and o.order_status not in ('CANCELLED','RETURNED')
                                then 1 else 0 end) paid_count,
                       sum(case when o.payment_status='PAID' and o.order_status not in ('CANCELLED','RETURNED')
                                then o.final_amount else 0 end) paid_amount
                FROM orders o WHERE o.created_at >= :start AND o.created_at < :end
                """ + scope.orders() + " GROUP BY cast(o.created_at as date), o.order_status", scope.params(),
                (rs, row) -> new Bucket(rs.getDate(1).toLocalDate(), rs.getString(2), rs.getLong(3),
                        rs.getLong(4), rs.getBigDecimal(5)));
    }

    public List<BestSeller> topProducts(Scope scope) {
        return jdbc.query("""
                SELECT p.id, p.name, sh.shop_name, sum(i.quantity) sold
                FROM orders o JOIN order_items i ON i.order_id=o.id
                JOIN product_skus s ON s.id=i.sku_id JOIN products p ON p.id=s.product_id
                JOIN shops sh ON sh.id=o.shop_id AND sh.id=p.shop_id
                WHERE o.created_at >= :start AND o.created_at < :end
                  AND o.payment_status='PAID' AND o.order_status NOT IN ('CANCELLED','RETURNED')
                """ + scope.orders() + " GROUP BY p.id, p.name, sh.shop_name ORDER BY sold DESC, p.id LIMIT 5",
                scope.params(), (rs, row) -> new BestSeller(rs.getLong(1), rs.getString(2),rs.getString(3),rs.getLong(4)));
    }

    public Operations operations(Scope scope) {
        return jdbc.queryForObject("""
                SELECT count(case when o.order_status='PENDING' then 1 end),
                       count(case when o.order_status='DELIVERED' and o.payment_method='COD' and o.payment_status='UNPAID' then 1 end),
                       coalesce(sum(case when o.order_status='DELIVERED' and o.payment_method='COD' and o.payment_status='UNPAID'
                                then o.final_amount else 0 end),0),
                       count(case when o.order_status in ('CANCELLED','RETURNED') and o.payment_status='PAID' then 1 end),
                       (select count(*) from product_skus s join products p on s.product_id=p.id
                        where s.paused=false and s.stock_quantity <= 5
                """ + scope.products() + """
                       ),
                       (select count(*) from products p where p.status='ACTIVE'
                """ + scope.products() + ") FROM orders o WHERE 1=1" + scope.orders(), scope.params(),
                (rs, row) -> new Operations(rs.getLong(1), rs.getLong(2), rs.getBigDecimal(3),
                        rs.getLong(4), rs.getLong(5), rs.getLong(6)));
    }

    public Platform platform() {
        return jdbc.queryForObject("""
                SELECT count(case when role='ROLE_CUSTOMER' then 1 end),
                       count(case when role='ROLE_SELLER' then 1 end), (select count(*) from shops)
                FROM users
                """, Map.of(), (rs, row) -> new Platform(rs.getLong(1),rs.getLong(2),rs.getLong(3)));
    }
}

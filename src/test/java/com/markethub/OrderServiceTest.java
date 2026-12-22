package com.markethub;

import static org.assertj.core.api.Assertions.assertThat;

import com.markethub.orders.domain.CustomerOrder;
import com.markethub.orders.domain.OrderItem;
import com.markethub.orders.service.OrderService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class OrderServiceTest {
    @Test
    void totalIsTheSumOfOrderLineSnapshots() {
        CustomerOrder order = new CustomerOrder(null, "Demo Buyer", "1 Example Street");
        order.addItem(new OrderItem("BOOK-01", "Java", new BigDecimal("12.50"), 2));
        order.addItem(new OrderItem("MUG-01", "Mug", new BigDecimal("4.25"), 1));

        assertThat(OrderService.total(order)).isEqualByComparingTo("29.25");
    }
}

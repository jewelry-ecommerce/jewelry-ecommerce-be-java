package com.pk.core.test.business;

import com.pk.core.business.shipping.GhnStatusMapper;
import com.pk.core.model.entity.OrderEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GhnStatusMapperTest {

    @Test
    void mapsDeliveredAndCancelStatuses() {
        assertEquals(OrderEntity.DELIVERED, GhnStatusMapper.toOrderStatus("delivered"));
        assertEquals(OrderEntity.DELIVERED, GhnStatusMapper.toOrderStatus("DELIVERED"));
        assertEquals(OrderEntity.CANCELLED, GhnStatusMapper.toOrderStatus("cancel"));
        assertEquals(OrderEntity.CANCELLED, GhnStatusMapper.toOrderStatus("returned"));
    }

    @Test
    void inTransitStatusesDoNotChangeOms() {
        assertNull(GhnStatusMapper.toOrderStatus("ready_to_pick"));
        assertNull(GhnStatusMapper.toOrderStatus("delivering"));
        assertNull(GhnStatusMapper.toOrderStatus("transporting"));
        assertNull(GhnStatusMapper.toOrderStatus(null));
    }
}

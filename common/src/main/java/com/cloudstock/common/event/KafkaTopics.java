package com.cloudstock.common.event;

public final class KafkaTopics {

    public static final String PRODUCT_CREATED = "cloudstock.product.created";
    public static final String PRODUCT_UPDATED = "cloudstock.product.updated";
    public static final String PRODUCT_DELETED = "cloudstock.product.deleted";
    public static final String ORDER_CONFIRMED = "cloudstock.order.confirmed";
    public static final String INVENTORY_RESERVED = "cloudstock.inventory.reserved";
    public static final String INVENTORY_REJECTED = "cloudstock.inventory.rejected";

    private KafkaTopics() {
    }
}

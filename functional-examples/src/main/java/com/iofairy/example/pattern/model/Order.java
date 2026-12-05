/*
 * Copyright (C) 2021 iofairy, <https://github.com/io-fairy/functional>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.iofairy.example.pattern.model;

/**
 * Order model for the null-pattern demo.
 *
 * @author GG
 * @since 0.7.1
 */
public class Order {
    public String orderId;
    public double price;
    public User buyer;

    public Order(String orderId, double price, User buyer) {
        this.orderId = orderId;
        this.price = price;
        this.buyer = buyer;
    }

    @Override
    public String toString() {
        return "Order{" +
                "orderId='" + orderId + '\'' +
                ", price=" + price +
                ", buyer=" + buyer +
                '}';
    }
}

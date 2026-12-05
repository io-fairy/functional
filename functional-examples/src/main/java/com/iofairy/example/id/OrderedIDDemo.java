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
package com.iofairy.example.id;

import com.iofairy.id.OrderedID;
import com.iofairy.lambda.RT1;

import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

/**
 * OrderedID Demo: ordered self-increment IDs per classification key
 * (thread-safe, with optional standby generator).
 *
 * @author GG
 * @since 0.7.1
 */
public class OrderedIDDemo {
    public static void main(String[] args) throws Exception {
        System.out.println(">>>>> nextId <<<<<");
        System.out.println("nextId(): " + OrderedID.nextId());
        System.out.println("nextId(\"2025-01-01\"): " + OrderedID.nextId("2025-01-01"));
        System.out.println("nextId(\"ABC_2025-01-01\"): " + OrderedID.nextId("ABC_2025-01-01"));

        System.out.println(">>>>> concurrent generation (30 threads x 100) <<<<<");
        Set<Long> ids = new ConcurrentSkipListSet<>();
        for (int i = 0; i < 30; i++) {
            new Thread(() -> {
                for (int j = 0; j < 100; j++) {
                    ids.add(OrderedID.nextId());
                }
            }).start();
        }
        Thread.sleep(1000);
        System.out.println("generated: " + ids.size() + " unique ids");
        System.out.println("allMaxIds: " + OrderedID.allMaxIds());

        System.out.println(">>>>> standby generator (fallback when generation fails) <<<<<");
        RT1<String, Long, Throwable> standbyIdGenerator = key -> 50L;
        long id = OrderedID.nextId("STANDBY-202501", standbyIdGenerator);
        System.out.println("standby id: " + id);
    }
}

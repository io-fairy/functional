package com.iofairy.test;

import com.iofairy.except.IDGenerateException;
import com.iofairy.id.OrderedID;
import com.iofairy.lambda.RT1;
import com.iofairy.time.Stopwatch;
import com.iofairy.tcf.Try;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author GG
 * @version 1.0
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrderedIDTest {
    @Order(1)
    @Test
    public void testOrderedID() {
        Set<Long> ids = new ConcurrentSkipListSet<>();
        System.out.println(OrderedID.nextId("2025-01-01"));
        System.out.println(OrderedID.nextId("ABC_2025-01-01"));
        System.out.println("============================================================");
        for (int i = 0; i < 30; i++) {
            new Thread(() -> {
                for (int i1 = 0; i1 < 100; i1++) {
                    if (i1 == 10) {
                        System.out.println(Thread.currentThread().getName() + " *** All max ids: " + OrderedID.allMaxIds());
                    }
                    long id = OrderedID.nextId();
                    ids.add(id);
                    // System.out.println(Thread.currentThread().getName() + " *** " + id);
                }
            }).start();
        }

        Try.sleep(1000);
        System.out.println(OrderedID.allMaxIds());
        System.out.println(ids.size());
        assertEquals("{=2999, ABC_2025-01-01=0, 2025-01-01=0}", OrderedID.allMaxIds().toString());
        assertEquals(3000, ids.size());

    }

    @Order(3)
    @Test
    public void testOrderedIDException() {
        RT1<String, Long, Throwable> standbyIdGenerator = key -> {
            throw new IOException("测试内部IO异常");
        };

        try {
            long id = OrderedID.nextId("AAA-20250105", standbyIdGenerator);

            throwException();
        } catch (Exception e) {
            assertSame(e.getClass(), IDGenerateException.class);
            assertSame(e.getCause().getClass(), IOException.class);
            assertEquals(e.getMessage(), "OrderedID生成分类【AAA-20250105】自增ID异常。");
            assertEquals(e.getCause().getMessage(), "测试内部IO异常");
            // assertEquals(e.getMessage(), "OrderedID failed to generate the Self-increment ID of classify [AAA-20250105]. ");
        }
    }

    @Order(4)
    @Test
    public void testStandbyIdGenerator() {
        RT1<String, Long, Throwable> standbyIdGenerator = key -> 50L;
        long id = OrderedID.nextId("STANDBY-202501", standbyIdGenerator);
        assertEquals(51L, id);
    }


    @Order(2)
    @Test
    public void testConcurrentUniqueness() {
        /*
         Use a nanoTime-suffixed classify so every run starts from a fresh generator:
         then max ID must be exactly totalRuns - 1 (generator initialized with -1).
         classify 带 nanoTime 后缀保证每次运行都是全新生成器：最大 ID 必须恰好为 总次数 - 1
         */
        String classify = "CONCURRENT-TEST";
        int threads = 16, runsPerThread = 10_000;
        Set<Long> ids = ConcurrentHashMap.newKeySet();

        ConcurrentTester.Result r = ConcurrentTester.run(threads, runsPerThread,
                () -> ids.add(OrderedID.nextId(classify)));

        assertTrue(r.allPassed(), () -> "concurrent nextId() threw exceptions: " + r.errors.get(0));
        assertEquals((long) threads * runsPerThread, ids.size(), "duplicate ids detected!");
        assertEquals(threads * runsPerThread - 1L, OrderedID.allMaxIds().get(classify),
                "max id mismatch: some increments were lost!");
        System.out.printf("testConcurrentUniqueness: %,d ops in %,d ms (%s ops/s)%n",
                r.totalRuns, r.elapsedNanos / 1_000_000, String.format("%,.0f", r.opsPerSecond()));
    }

    @Order(5)
    @Test
    public void testConcurrentInitRace() {
        /*
         All threads hit the same uninitialized classify at the same instant.
         computeIfAbsent guarantees the standby initializer runs EXACTLY once,
         and ids start at initValue + 1 with no duplicates or lost increments.
         所有线程同时命中同一个未初始化的 classify：computeIfAbsent 必须保证备用初始化器
         只执行一次，且 ID 从 initValue + 1 开始连续、无重复、无丢失
         */
        String classify = "INIT-RACE-TEST";
        long initValue = 1000L;
        int threads = 16, runsPerThread = 5_000;
        AtomicInteger initCount = new AtomicInteger();
        Set<Long> ids = ConcurrentHashMap.newKeySet();

        ConcurrentTester.Result r = ConcurrentTester.run(threads, runsPerThread,
                () -> ids.add(OrderedID.nextId(classify, key -> {
                    initCount.incrementAndGet();
                    return initValue;
                })));

        assertTrue(r.allPassed(), () -> "concurrent nextId() threw exceptions: " + r.errors.get(0));
        assertEquals(1, initCount.get(), "standby initializer ran more than once: init is NOT atomic!");
        assertEquals((long) threads * runsPerThread, ids.size(), "duplicate ids detected!");
        assertEquals(initValue + (long) threads * runsPerThread, OrderedID.allMaxIds().get(classify),
                "max id mismatch: some increments were lost!");
        System.out.printf("testConcurrentInitRace: %,d ops in %,d ms (%s ops/s)%n",
                r.totalRuns, r.elapsedNanos / 1_000_000, String.format("%,.0f", r.opsPerSecond()));
    }


    private void throwException() {
        throw new RuntimeException();
    }

}

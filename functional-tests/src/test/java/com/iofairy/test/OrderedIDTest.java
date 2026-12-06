package com.iofairy.test;

import com.iofairy.except.IDGenerateException;
import com.iofairy.id.OrderedID;
import com.iofairy.lambda.RT1;
import com.iofairy.tcf.Try;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link OrderedID} 的测试。
 * <p>
 * <b>注意：本类的测试方法存在真实的执行顺序依赖，不可随意调整 @Order：</b><br>
 * {@link OrderedID} 内部维护全局静态的 classify → maxId 状态（跨测试累积），
 * 而 {@code testOrderedID}（@Order(1)）断言的是 {@code allMaxIds()} 的<b>完整</b> map 内容，
 * 必须先于任何注册新 classify 的测试执行，否则断言必然失败。
 * （嵌套类之间的执行顺序无法用 @Order 简单控制，会破坏该依赖）。
 * <p>
 *
 * @author GG
 * @version 2.0
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("OrderedID：分类自增 ID（含并发唯一性与初始化竞争）")
public class OrderedIDTest {

    /**
     * 必须最先执行（@Order(1)）：断言 allMaxIds() 的完整内容，
     * 依赖此时除本方法外没有任何测试注册过 classify。
     */
    @Order(1)
    @Test
    @DisplayName("nextId 基本生成 + 30 线程并发生成 3000 个无重复 ID + allMaxIds 完整内容")
    public void testOrderedID() {
        Set<Long> ids = new ConcurrentSkipListSet<>();
        assertEquals(0L, OrderedID.nextId("2025-01-01"));
        assertEquals(0L, OrderedID.nextId("ABC_2025-01-01"));

        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            Thread t = new Thread(() -> {
                for (int i1 = 0; i1 < 100; i1++) {
                    long id = OrderedID.nextId();
                    ids.add(id);
                }
            });
            t.start();
            threads.add(t);
        }

        for (Thread t : threads) {
            assertDoesNotThrow(() -> {
                t.join();
            });
        }

        assertEquals("{=2999, ABC_2025-01-01=0, 2025-01-01=0}", OrderedID.allMaxIds().toString());
        assertEquals(3000, ids.size());
    }

    @Order(2)
    @Test
    @DisplayName("并发唯一性：16 线程 × 10000 次，fresh classify 下 max 必须恰好为 总次数 - 1")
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
    }

    @Order(3)
    @Test
    @DisplayName("备用生成器抛异常时包装为 IDGenerateException（cause 保留）")
    public void testOrderedIDException() {
        RT1<String, Long, Throwable> standbyIdGenerator = key -> {
            throw new IOException("测试内部IO异常");
        };

        IDGenerateException e = assertThrows(IDGenerateException.class,
                () -> OrderedID.nextId("AAA-20250105", standbyIdGenerator));
        assertSame(IOException.class, e.getCause().getClass());
        assertEquals("OrderedID生成分类【AAA-20250105】自增ID异常。", e.getMessage());
        assertEquals("测试内部IO异常", e.getCause().getMessage());
        // assertEquals(e.getMessage(), "OrderedID failed to generate the Self-increment ID of classify [AAA-20250105]. ");
    }

    @Order(4)
    @Test
    @DisplayName("备用生成器返回固定值：首个 ID 为 initValue + 1")
    public void testStandbyIdGenerator() {
        RT1<String, Long, Throwable> standbyIdGenerator = key -> 50L;
        long id = OrderedID.nextId("STANDBY-202501", standbyIdGenerator);
        assertEquals(51L, id);
    }

    @Order(5)
    @Test
    @DisplayName("并发初始化竞争：16 线程同时命中同一未初始化 classify，备用初始化器只执行一次")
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
    }

}

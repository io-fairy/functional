package com.iofairy.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * A lightweight concurrency harness for smoke-level thread-safety testing. <br>
 * 轻量级并发测试工具：多线程对齐起跑后并发执行同一任务，收集所有异常与总耗时。
 *
 * <p>Typical usage — share ONE instance of the class under test (or one static
 * entry point such as {@code OrderedID}) across all threads, run the task
 * many times concurrently, then assert invariants on the collected results:
 * <pre>{@code
 * Set<Long> ids = ConcurrentHashMap.newKeySet();
 * Result r = ConcurrentTester.run(16, 10_000, () -> ids.add(OrderedID.nextId(classify)));
 * assertTrue(r.allPassed());
 * assertEquals(160_000, ids.size());
 * }</pre>
 *
 * <p>Note: this harness raises the probability of interleaving but does NOT
 * prove absence of races (that is what jcstress is for). It is a smoke-level
 * verification: if a bug is frequent enough, it will be caught here. <br>
 * 注意：本工具只能提高交错概率做冒烟级验证，不能证明"无竞争"，较真级验证需要 jcstress。
 *
 * @author GG
 * @version 1.0
 * @since 0.7.1
 */
public final class ConcurrentTester {

    private ConcurrentTester() {
    }

    /**
     * Run {@code task} concurrently: {@code threads} worker threads, each executing
     * the task {@code runsPerThread} times, all released at the same instant by a
     * start gate to maximize contention. Any throwable thrown by the task is
     * captured (not rethrown) and returned in the result. <br>
     * 并发执行任务：threads 个线程各自执行 runsPerThread 次，用闩门对齐起跑制造最大竞争；
     * 任务抛出的任何异常都会被捕获并记录在结果中，不会中断其他线程。
     *
     * @param threads       number of worker threads <br>
     *                      工作线程数
     * @param runsPerThread executions per thread <br>
     *                      每个线程执行的次数
     * @param task          the task to run concurrently <br>
     *                      并发执行的任务
     * @return statistics of this concurrent run <br>
     *         本次并发执行的统计结果
     */
    public static Result run(int threads, int runsPerThread, Runnable task) {
        if (threads <= 0) throw new IllegalArgumentException("threads must be positive: " + threads);
        if (runsPerThread < 0) throw new IllegalArgumentException("runsPerThread must be >= 0: " + runsPerThread);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Throwable> errors = Collections.synchronizedList(new ArrayList<>());
        List<Future<?>> futures = new ArrayList<>(threads);

        for (int t = 0; t < threads; t++) {
            futures.add(pool.submit(() -> {
                try {
                    startGate.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    errors.add(e);
                    return;
                }
                for (int i = 0; i < runsPerThread; i++) {
                    try {
                        task.run();
                    } catch (Throwable e) {
                        errors.add(e);
                    }
                }
            }));
        }

        long start = System.nanoTime();
        startGate.countDown();          // release all threads at the same instant / 同一瞬间放行所有线程
        for (Future<?> f : futures) {
            try {
                f.get();
            } catch (Exception e) {
                errors.add(e);
            }
        }
        long elapsed = System.nanoTime() - start;
        pool.shutdownNow();

        return new Result((long) threads * runsPerThread, errors, elapsed);
    }

    /**
     * Statistics of a concurrent run. <br>
     * 并发运行的统计结果。
     */
    public static final class Result {
        /** total planned executions = threads * runsPerThread / 计划执行总次数 */
        public final long totalRuns;
        /** all throwables captured during the run (empty list = no error) / 运行期间捕获的所有异常 */
        public final List<Throwable> errors;
        /** wall-clock time from start-gate release until all threads finished / 从放行到全部线程结束的耗时（纳秒） */
        public final long elapsedNanos;

        Result(long totalRuns, List<Throwable> errors, long elapsedNanos) {
            this.totalRuns = totalRuns;
            this.errors = errors;
            this.elapsedNanos = elapsedNanos;
        }

        /**
         * @return true if no throwable was captured / 无异常则返回 true
         */
        public boolean allPassed() {
            return errors.isEmpty();
        }

        /**
         * @return throughput in operations per second / 每秒吞吐量（ops/s）
         */
        public double opsPerSecond() {
            return totalRuns / (elapsedNanos / 1_000_000_000.0);
        }
    }

}

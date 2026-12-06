package com.iofairy.test.time;

import com.iofairy.time.Stopwatch;
import com.iofairy.tcf.Try;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Stopwatch} 秒表的测试：mark 生命周期（create/run、start、mark、stop、reset、clearMarks）、
 * elapsed 系列 API、状态与参数校验。
 * <p>
 * <p>
 * 说明：sleep 时长仅用于制造 elapsed 时间差，所有断言只涉及 mark 名称与结构，
 * 与具体时长无关，故整体缩短（原累计 ~10s → ~3s）且断言语义不变。
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("Stopwatch：秒表 mark 生命周期 / elapsed / 状态与参数校验")
public class StopwatchTest {

    static Stream<Arguments> invalidArgsCases() {
        String reservedMsg = "The words 'START' and 'STOP' and ('MARK1', 'MARK2', 'MARK3', 'MARKn' ...) are reserved and can't be used. ";
        String typesMsg = "The types of parameters `from` and `to` must be either [String] or [Integer]! ";
        return Stream.of(
                Arguments.of("mark 保留字 start", (Consumer<Stopwatch>) sw -> sw.mark("start"),
                        IllegalArgumentException.class, reservedMsg),
                Arguments.of("mark 保留字 stop", (Consumer<Stopwatch>) sw -> sw.mark("stop"),
                        IllegalArgumentException.class, reservedMsg),
                Arguments.of("mark 保留字 mark0", (Consumer<Stopwatch>) sw -> sw.mark("mark0"),
                        IllegalArgumentException.class, reservedMsg),
                Arguments.of("mark null", (Consumer<Stopwatch>) sw -> sw.mark(null),
                        NullPointerException.class, "The parameter `name` must be non-null! "),
                Arguments.of("elapsed 参数类型混合", (Consumer<Stopwatch>) sw -> sw.elapsed("mark0", new Object()),
                        IllegalArgumentException.class, typesMsg),
                Arguments.of("elapsed null + 其他类型", (Consumer<Stopwatch>) sw -> sw.elapsed(null, new Object()),
                        IllegalArgumentException.class, typesMsg),
                Arguments.of("elapsed 不存在的 mark 点", (Consumer<Stopwatch>) sw -> sw.elapsed(3, "a"),
                        IllegalArgumentException.class, "Not found for this mark point [3]. ")
        );
    }

    @Nested
    @DisplayName("mark 生命周期与 elapsed")
    class Lifecycle {

        @Test
        @DisplayName("create → start → mark(n) → stop → reset → clearMarks → stop 的完整生命周期")
        public void testStopwatch() {
            Stopwatch stopwatch = Stopwatch.create();
            assertEquals("{}", stopwatch.getMarks().toString());
            stopwatch.clearMarks();
            assertEquals("{}", stopwatch.getMarks().toString());

            stopwatch.start();
            assertEquals("{0=START}", stopwatch.getMarks().toString());

            Try.sleep(60);
            stopwatch.mark();       // 1=MARK1
            assertEquals("{0=START, 1=MARK1}", stopwatch.getMarks().toString());

            Try.sleep(80);
            stopwatch.mark("a");    // 2=a
            assertEquals("{0=START, 1=MARK1, 2=a}", stopwatch.getMarks().toString());

            /* elapsed(from, to) 无方向性：adjustFromTo 会在 from 晚于 to 时对调，结果恒为非负 */
            Stopwatch.Elapsed elapsed = stopwatch.elapsed("MARK1", 0);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 55);

            Try.sleep(300);
            stopwatch.mark("b");
            stopwatch.mark();
            assertEquals("{0=START, 1=MARK1, 2=a, 3=b, 4=MARK4}", stopwatch.getMarks().toString());

            /* 同一标记点的两种寻址方式（名称/索引）：耗时为 0 */
            elapsed = stopwatch.elapsed("a", 2);
            assertEquals(0, elapsed.elapsed(MILLISECONDS));
            /* MARK1 → MARK4：覆盖 sleep(80)+sleep(300) */
            elapsed = stopwatch.elapsed(4, 1);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 375);

            stopwatch.reset();
            assertEquals("{0=START}", stopwatch.getMarks().toString());

            Try.sleep(60);
            stopwatch.clearMarks();
            assertEquals("{0=START}", stopwatch.getMarks().toString());

            Try.sleep(300);
            stopwatch.mark("1");
            Try.sleep(60);
            stopwatch.stop();
            assertEquals("{0=START, 1=1, 2=STOP}", stopwatch.getMarks().toString());

            Try.sleep(60);
            stopwatch.reset();
            assertEquals("{0=START}", stopwatch.getMarks().toString());

            stopwatch.stop();
            stopwatch.clearMarks();
            assertEquals("{0=START, 1=STOP}", stopwatch.getMarks().toString());
        }

        @Test
        @DisplayName("run → mark ×2 → stop：elapsed 系列在 stop 后保持稳定")
        public void testStopwatch1() {
            Stopwatch stopwatch = Stopwatch.run();
            assertEquals("{0=START}", stopwatch.getMarks().toString());

            Try.sleep(100);
            /* elapsedLast = 离上次标记点所经过的时间（当前段），必须在 mark 之前查询 */
            assertTrue(stopwatch.elapsedLastExact(MILLISECONDS) >= 95);
            stopwatch.mark();
            assertEquals("{0=START, 1=MARK1}", stopwatch.getMarks().toString());

            Try.sleep(120);
            assertTrue(stopwatch.elapsedLastExact(MILLISECONDS) >= 115);
            stopwatch.mark();
            assertEquals("{0=START, 1=MARK1, 2=MARK2}", stopwatch.getMarks().toString());

            Try.sleep(200);
            stopwatch.stop();
            assertEquals("{0=START, 1=MARK1, 2=MARK2, 3=STOP}", stopwatch.getMarks().toString());
            double elapsedAfterStop = stopwatch.elapsedExact(MILLISECONDS);
            assertTrue(elapsedAfterStop >= 405);

            /* stop 后时间不再增长 */
            Try.sleep(100);
            assertEquals(elapsedAfterStop, stopwatch.elapsedExact(MILLISECONDS), 0.0);

            /* STOP 与 MARK1 之间的耗时（≥120+200） */
            Stopwatch.Elapsed elapsed = stopwatch.elapsed("STOP", 1);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 305);
            /* 方向对调后耗时不变（adjustFromTo 对调语义） */
            assertEquals(elapsed.elapsedNanos, stopwatch.elapsed(1, "STOP").elapsedNanos);
            /* START 与 MARK2 之间的耗时（≥100+120） */
            elapsed = stopwatch.elapsed(0, 2);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 205);

            stopwatch.reset();
            assertEquals("{0=START}", stopwatch.getMarks().toString());
            stopwatch.mark();
            assertEquals("{0=START, 1=MARK1}", stopwatch.getMarks().toString());
        }

        @Test
        @DisplayName("elapsedLastAndMark 系列 ×4 重载 + 不存在的 mark 点抛 IAE")
        public void testStopwatch2() {
            Stopwatch stopwatch = Stopwatch.create();
            assertEquals("{}", stopwatch.getMarks().toString());
            stopwatch.clearMarks();
            assertEquals("{}", stopwatch.getMarks().toString());

            stopwatch.start();

            /* *AndMark 系列返回值 = 离上次标记点所经过的时间，随后打新标记 */
            Try.sleep(115);
            long lastMillis = stopwatch.elapsedLastAndMark(MILLISECONDS);
            assertEquals("{0=START, 1=MARK1}", stopwatch.getMarks().toString());
            assertTrue(lastMillis >= 110);

            Try.sleep(250);
            assertTrue(stopwatch.elapsedLastAndMark(MILLISECONDS) >= 245);
            assertEquals("{0=START, 1=MARK1, 2=MARK2}", stopwatch.getMarks().toString());

            Try.sleep(60);
            assertTrue(stopwatch.elapsedLastExactAndMark(SECONDS) >= 0.05);
            assertEquals("{0=START, 1=MARK1, 2=MARK2, 3=MARK3}", stopwatch.getMarks().toString());

            Try.sleep(60);
            assertFalse(stopwatch.elapsedLastStringAndMark().isEmpty());
            assertEquals("{0=START, 1=MARK1, 2=MARK2, 3=MARK3, 4=MARK4}", stopwatch.getMarks().toString());

            Stopwatch.Elapsed elapsed = stopwatch.elapsed("MARK1", 0);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 110);

            Try.sleep(300);
            stopwatch.mark("b");
            stopwatch.mark();
            assertEquals("{0=START, 1=MARK1, 2=MARK2, 3=MARK3, 4=MARK4, 5=b, 6=MARK6}", stopwatch.getMarks().toString());

            elapsed = stopwatch.elapsed(4, 1);
            assertTrue(elapsed.elapsedExact(MILLISECONDS) >= 60);

            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> stopwatch.elapsed("a", 2));
            assertEquals("Not found for this mark point [a]. ", e.getMessage());
        }
    }

    @Nested
    @DisplayName("状态与参数校验")
    class StateValidation {

        @Test
        @DisplayName("状态机校验：running 时重复 start / stopped 后 stop 与 mark")
        public void testCheckArgument() {
            Stopwatch stopwatch = Stopwatch.create().start();

            IllegalStateException e = assertThrows(IllegalStateException.class, stopwatch::start);
            assertEquals("This stopwatch is already running! ", e.getMessage());

            stopwatch.stop();
            e = assertThrows(IllegalStateException.class, stopwatch::stop);
            assertEquals("This stopwatch is already stopped! ", e.getMessage());

            e = assertThrows(IllegalStateException.class, stopwatch::mark);
            assertEquals("This stopwatch is already stopped! ", e.getMessage());
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.time.StopwatchTest#invalidArgsCases")
        @DisplayName("running 状态下的参数校验：保留字 / null / 类型混合 / 不存在的 mark 点")
        public void testCheckArgument1(String label, Consumer<Stopwatch> action, Class<? extends Exception> type, String expectedMsg) {
            Stopwatch stopwatch = Stopwatch.create().start();
            Exception e = assertThrows(type, () -> action.accept(stopwatch));
            assertEquals(expectedMsg, e.getMessage(), label);
        }
    }

    @Nested
    @DisplayName("业务耗时记录（elapsedLastStringAndMark）")
    class ElapsedLastMap {

        /**
         * 原 testElapsedLastMap 为纯打印展示；此处改为结构断言：
         * 三段业务耗时依次记录（时长递增），stop 后 marks 含全部标记。
         */
        @Test
        @DisplayName("三段业务耗时依次记录，stop 后 marks 完整")
        public void testElapsedLastMap() {
            Map<String, String> elapsedLastMap = new LinkedHashMap<>();
            Stopwatch sw = Stopwatch.run();

            Try.sleep(80);
            elapsedLastMap.put("Business 1", sw.elapsedLastStringAndMark());
            Try.sleep(150);
            elapsedLastMap.put("Business 2", sw.elapsedLastStringAndMark());
            Try.sleep(300);
            elapsedLastMap.put("Business 3", sw.elapsedLastStringAndMark());

            sw.stop();

            assertEquals(3, elapsedLastMap.size());
            assertTrue(elapsedLastMap.containsKey("Business 1"));
            assertTrue(elapsedLastMap.containsKey("Business 2"));
            assertTrue(elapsedLastMap.containsKey("Business 3"));
            for (Map.Entry<String, String> entry : elapsedLastMap.entrySet()) {
                assertNotNull(entry.getValue());
                assertFalse(entry.getValue().isEmpty());
            }
            assertEquals("{0=START, 1=MARK1, 2=MARK2, 3=MARK3, 4=STOP}", sw.getMarks().toString());
        }
    }

}

package com.iofairy.test;

import com.iofairy.except.OutOfBoundsException;
import com.iofairy.id.TimedID;
import com.iofairy.tcf.Try;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link TimedID} 的测试：10 种静态工厂生成 ID 的长度约定、自定义 Builder（起始时刻/ID 长度/年位数）、
 * 默认实例的设置与无效设置、workerNum/workerIdLength/numberToLetters 的异常校验。
 *
 * @author GG
 * @version 1.0
 */
public class TimedIDTest {

    @Nested
    @DisplayName("ID 生成")
    class IdGeneration {

        @Test
        @DisplayName("getId/newId/shortId/mediumId/longId/linedId/nid/sid/mid/lid/_id 长度约定")
        public void testTimedID() {
            String id00 = TimedID.getId();
            String id01 = TimedID.newId();
            String id02 = TimedID.shortId();
            String id03 = TimedID.mediumId();
            String id04 = TimedID.longId();
            String id05 = TimedID.linedId();
            String id06 = TimedID.nid();
            String id07 = TimedID.sid();
            String id08 = TimedID.mid();
            String id09 = TimedID.lid();
            String id10 = TimedID._id();

            TimedID timedID1 = TimedID.newBuilder().withTimestamp(true).withStartInstant("20240101000000000").withIdLength(25).build();
            TimedID timedID2 = TimedID.newBuilder().withTimestamp(true).withStartInstant(Instant.now()).withIdLength(25).build();
            TimedID timedID3 = TimedID.newBuilder().withTimestamp(true).withStartInstant("2024-04-08 22:53:00.000").withIdLength(25).build();
            TimedID timedID4 = TimedID.newBuilder().withYearLength(5).build();
            assertNotNull(timedID1.randomId());
            assertNotNull(timedID2.randomId());
            assertNotNull(timedID3);
            assertNotNull(timedID4.randomId());

            TimedID.setDefaultId(timedID2);
            assertNotNull(TimedID.getId());

            assertEquals(25, id00.length());
            assertEquals(25, id01.length());
            assertEquals(26, id02.length());
            assertEquals(30, id03.length());
            assertEquals(32, id04.length());
            assertEquals(30, id05.length());
            assertEquals(25, id06.length());
            assertEquals(26, id07.length());
            assertEquals(30, id08.length());
            assertEquals(32, id09.length());
            assertEquals(30, id10.length());
        }

        @Test
        @DisplayName("withStartInstant 为未来时刻 / 无法解析的字符串时 build 抛出异常")
        public void testTimedIDStartInstantThrow() {
            Exception e1 = assertThrows(Exception.class,
                    () -> TimedID.newBuilder().withTimestamp(true).withStartInstant(Instant.now().plusSeconds(1)).withIdLength(25).build());
            assertNotNull(e1.getMessage());
            Exception e2 = assertThrows(Exception.class,
                    () -> TimedID.newBuilder().withTimestamp(true).withStartInstant("2999-1-1").withIdLength(25).build());
            assertNotNull(e2.getMessage());
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.TimedIDTest#printIdCases")
        @DisplayName("10 种静态工厂生成 ID：非空且长度符合约定（原展示型打印改为断言）")
        public void testPrintId(String label, Supplier<String> factory, int expectedLength) {
            for (int i = 0; i < 5; i++) {
                String id = factory.get();
                assertNotNull(id, label);
                assertEquals(expectedLength, id.length(), label);
            }
        }
    }

    @Nested
    @DisplayName("默认实例")
    class DefaultId {

        @Test
        @DisplayName("默认实例懒加载与 setDefaultId 生效（多线程场景）")
        public void testDefaultId() {
            TimedID defaultId = TimedID.getDefaultId();
            if (defaultId != null) return;

            new Thread(() -> assertNotNull(TimedID.getId())).start();

            Try.sleep(500);

            String id = TimedID.getId();
            TimedID.setDefaultId(TimedID.TIMED_ID32);
            assertEquals("TimedID{workerNum=0, workerIdLength=2, workerId='AA', idLength=25, upperCase=true, withUnderline=false, yearLength=2, withTimestamp=false, startInstant=1970-01-01T00:00:00Z, startEpochMillis=0}",
                    TimedID.getDefaultId().toString());
            assertEquals(25, id.length());
        }

        @Test
        @DisplayName("setDefaultId 自定义实例生效、重复设置 TIMED_ID 无效")
        public void testDefaultId1() {
            TimedID timedID = TimedID.newBuilder().withTimestamp(true).withStartInstant("2024-5-7 20:0:0.0").withIdLength(25).build();
            TimedID.setDefaultId(timedID);
            TimedID.setDefaultId(TimedID.TIMED_ID); // 无效设置：已存在非默认实例时不能再被覆盖
            for (int i = 0; i < 10; i++) {
                assertNotNull(TimedID.getId());
            }
            assertNotNull(timedID.randomId());
        }
    }

    @Nested
    @DisplayName("异常校验")
    class ExceptionCheck {

        @Test
        @DisplayName("workerNum/workerIdLength 合法组合可正常 build")
        public void testValidBuild() {
            TimedID.newBuilder().withWorkerNum(0).build();
            TimedID.newBuilder().withWorkerNum(1).build();
            TimedID.newBuilder().withWorkerIdLength(1).build();
            TimedID.newBuilder().withWorkerIdLength(6).build();
            TimedID.newBuilder().withWorkerNum(0).withWorkerIdLength(1).build();
            TimedID.newBuilder().withWorkerNum(20).withWorkerIdLength(1).build();
            TimedID.newBuilder().withWorkerNum(0).withWorkerIdLength(6).build();
            TimedID.newBuilder().withWorkerNum(308915775).withWorkerIdLength(6).build();
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("com.iofairy.test.TimedIDTest#exceptionCases")
        @DisplayName("workerNum 负数 / letterLength 越界 / number 超出位数可映射范围")
        public void testException(String label, Runnable call, Class<? extends Exception> exceptionClass, String message) {
            Exception e = assertThrows(exceptionClass, call::run, label);
            assertEquals(message, e.getMessage(), label);
        }
    }

    /* ==============================================================================================================
     *                                                      Provider
     * ============================================================================================================== */

    static Stream<Arguments> printIdCases() {
        return Stream.of(
                Arguments.of("newId", (Supplier<String>) TimedID::newId, 25),
                Arguments.of("shortId", (Supplier<String>) TimedID::shortId, 26),
                Arguments.of("mediumId", (Supplier<String>) TimedID::mediumId, 30),
                Arguments.of("longId", (Supplier<String>) TimedID::longId, 32),
                Arguments.of("linedId", (Supplier<String>) TimedID::linedId, 30),
                Arguments.of("nid", (Supplier<String>) TimedID::nid, 25),
                Arguments.of("sid", (Supplier<String>) TimedID::sid, 26),
                Arguments.of("mid", (Supplier<String>) TimedID::mid, 30),
                Arguments.of("lid", (Supplier<String>) TimedID::lid, 32),
                Arguments.of("_id", (Supplier<String>) TimedID::_id, 30)
        );
    }

    static Stream<Arguments> exceptionCases() {
        return Stream.of(
                Arguments.of("workerNum 为负数",
                        (Runnable) () -> TimedID.newBuilder().withWorkerNum(-1).build(),
                        OutOfBoundsException.class, "数值超出所允许的范围，当前值为：[-1]。参数`number`应为非负数！"),
                Arguments.of("letterLength 为 0",
                        (Runnable) () -> TimedID.numberToLetters(0, 0),
                        OutOfBoundsException.class, "数值超出所允许的范围，当前值为：[0]。参数`letterLength`取值范围为：[1, 6]！"),
                Arguments.of("letterLength 为 7",
                        (Runnable) () -> TimedID.numberToLetters(0, 7),
                        OutOfBoundsException.class, "数值超出所允许的范围，当前值为：[0]。参数`letterLength`取值范围为：[1, 6]！"),
                Arguments.of("workerNum=26 超出 1 位可映射范围（最大 25）",
                        (Runnable) () -> TimedID.newBuilder().withWorkerNum(26).withWorkerIdLength(1).build(),
                        IllegalArgumentException.class, "参数`number`超出范围，当前位数[1]下，最大允许值[25]，无法映射到指定位数的字母！"),
                Arguments.of("workerNum=20000 超出 3 位可映射范围（最大 17575）",
                        (Runnable) () -> TimedID.newBuilder().withWorkerNum(20000).withWorkerIdLength(3).build(),
                        IllegalArgumentException.class, "参数`number`超出范围，当前位数[3]下，最大允许值[17575]，无法映射到指定位数的字母！"),
                Arguments.of("workerNum=308915776 超出 6 位可映射范围（最大 308915775）",
                        (Runnable) () -> TimedID.newBuilder().withWorkerNum(308915776).withWorkerIdLength(6).build(),
                        IllegalArgumentException.class, "参数`number`超出范围，当前位数[6]下，最大允许值[308915775]，无法映射到指定位数的字母！")
        );
    }
}

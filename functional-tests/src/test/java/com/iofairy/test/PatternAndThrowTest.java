package com.iofairy.test;

import com.iofairy.lambda.RT1;
import com.iofairy.tcf.Try;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import javax.xml.stream.XMLStreamException;
import java.io.IOException;
import java.lang.invoke.StringConcatException;

import static com.iofairy.pattern.Pattern.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code match} 模式匹配（IGNORECASE）携带受检异常（RT1 lambda）场景的测试：
 * 命中各分支、orWith 兜底、异常传播（via Try.tcf / 方法级 throws）与协变返回值。
 * <p>
 * （isThrow=false 时不应有任何异常，一旦抛出测试即失败），
 *
 * @author GG
 * @version 2.0
 */
@DisplayName("Pattern + Throw：携带受检异常的 match 匹配链")
public class PatternAndThrowTest {

    @Nested
    @DisplayName("命中各分支")
    class MatchResults {

        @Test
        @DisplayName("with(boolean 条件) 分支命中，后续 when(IGNORECASE) 不再覆盖")
        public void testStringValueAndThrow0() throws IOException, StringConcatException, XMLStreamException {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            // ignore case match
            String matchRes1 = match(str, IGNORECASE)
                    .with((String) null,        v -> isThrow ? nullException(isThrow) : "match null")
                    .when("abcd",               v -> "match abcd")
                    .with("abcdefg",            v -> isThrow ? xmlException(isThrow) : "match abcdefg")
                    .with("abcd1",              v -> isThrow ? concatException(isThrow) : "match abcd1")
                    .with("abcd123",            v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                    .with(str.contains("H"),    v -> isThrow ? ioException(isThrow, "IOException...") : "str.contains(\"H\")")
                    .when("abcde123.$fGHIj",    v -> "ignore case match")
                    .orElse(                    v -> "no match");
            assertEquals("str.contains(\"H\")", matchRes1);
        }

        @Test
        @DisplayName("RT1 协变返回值（Object ← String）直接作为 with 的处理分支")
        public void testCovarianceAndThrow() throws IOException, StringConcatException, XMLStreamException {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;

            RT1<Object, String, StringConcatException> ossRT1 = v -> isThrow ? concatException(isThrow) : "str.contains(\"f\")";
            // ignore case match
            String matchRes1 = match(str, IGNORECASE)
                    .with((String) null,        v -> isThrow ? nullException(isThrow) : "match null")
                    .when("abcd",               v -> "match abcd")
                    .with("abcdefg",            v -> isThrow ? xmlException(isThrow) : "match abcdefg")
                    .with(str.contains("f"),    ossRT1)
                    .with(str.contains("H"),    v -> isThrow ? ioException(isThrow, "IOException...") : "str.contains(\"H\")")
                    .when("abcde123.$fGHIj",    v -> "ignore case match")
                    .orElse(                    v -> "no match");
            assertEquals("str.contains(\"f\")", matchRes1);
        }

        @Test
        @DisplayName("所有 with 都未命中时落到 when(IGNORECASE) 分支")
        public void testStringValueAndThrow1() throws IOException, StringConcatException, XMLStreamException {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            // ignore case match
            String matchRes1 = match(str, IGNORECASE)
                    .with((String) null,
                            v -> isThrow ? nullException(isThrow) : "match null")
                    .when("abcd",
                            v -> "match abcd")
                    .with("abcdefg",
                            v -> isThrow ? xmlException(isThrow) : "match abcdefg")
                    .with("abcd1",
                            v -> isThrow ? concatException(isThrow) : "match abcd1")
                    .with("abcd123",
                            v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                    .with(str.contains("X"),
                            v -> isThrow ? ioException(isThrow, "IOException...") : "str.contains(\"H\")")
                    .when("abcde123.$fGHIj",
                            v -> "ignore case match")
                    .orElse(v -> "no match");
            assertEquals("ignore case match", matchRes1);
        }

        @Test
        @DisplayName("全 with 链（无 when）命中最后一个分支")
        public void testStringValueAndThrow2() throws IOException, StringConcatException {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            // ignore case match
            String matchRes1 = match(str, IGNORECASE)
                    .with((String) null,
                            v -> isThrow ? concatException(isThrow) : "match null")
                    .with("abcd",
                            v -> "match abcd")
                    .with("abcd1",
                            v -> isThrow ? concatException(isThrow) : "match abcd1")
                    .with("abcd123",
                            v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                    .with("abcde123.$fGHIj",
                            v -> isThrow ? ioException(isThrow, "IOException...") : "ignore case match")
                    .orElse(v -> "no match");

            assertEquals("ignore case match", matchRes1);
        }

        @Test
        @DisplayName("Try.tcf 包裹 match 链：命中后正常返回")
        public void testStringValueAndThrow3() {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            // ignore case match
            String matchRes1 = Try.tcf(() ->
                    match(str, IGNORECASE)
                            .with((String) null,
                                    v -> isThrow ? concatException(isThrow) : "match null")
                            .with("abcd",
                                    v -> "match abcd")
                            .with("abcd1",
                                    v -> isThrow ? concatException(isThrow) : "match abcd1")
                            .with("abcd123",
                                    v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                            .with("abcde123.$fGHIj",
                                    v -> isThrow ? ioException(isThrow, "IOException...") : "ignore case match")
                            .orElse(v -> "no match")
            );

            assertEquals("ignore case match", matchRes1);
        }

        @Test
        @DisplayName("全未命中时走 orWith 兜底分支")
        public void testStringValueAndThrow7() throws IOException, StringConcatException {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            boolean isMatch = true;
            // ignore case match
            String matchRes1 = match(str, IGNORECASE)
                    .with((String) null,
                            v -> isThrow ? concatException(isThrow) : "match null")
                    .when("abcd",
                            v -> "match abcd")
                    .with("abcd1",
                            v -> isThrow ? concatException(isThrow) : "match abcd1")
                    .with("abcd123",
                            v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                    .with("abcde123.$f",
                            v -> isThrow ? ioException(isMatch, "IOException...") : "ignore case match")
                    .orWith(
                            v -> isThrow ? ioException(isThrow, "IOException...") : "no match");

            assertEquals("no match", matchRes1);
        }
    }

    @Nested
    @DisplayName("异常传播（isThrow=true 分支返回 null）")
    class ThrowPropagation {

        @Test
        @DisplayName("with 分支抛 IOException：Try.tcf 捕获后返回 null")
        public void testStringValueAndThrow4() {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            boolean isMatch = true;
            // ignore case match
            String matchRes1 = Try.tcf(() ->
                    match(str, IGNORECASE)
                            .with((String) null,
                                    v -> isThrow ? concatException(isThrow) : "match null")
                            .when("abcd",
                                    v -> "match abcd")
                            .with("abcd1",
                                    v -> isThrow ? concatException(isThrow) : "match abcd1")
                            .with("abcd123",
                                    v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                            .with("abcde123.$fGHIj",
                                    v -> !isThrow ? ioException(isMatch, "IOException...") : "ignore case match")
                            .orElse(v -> "no match")
            );

            assertNull(matchRes1);
        }

        @Test
        @DisplayName("with 分支抛带消息的 IOException：Try.tcf 捕获后返回 null")
        public void testStringValueAndThrow5() {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            boolean isMatch = true;
            // ignore case match
            String matchRes1 = Try.tcf(() ->
                    match(str, IGNORECASE)
                            .with((String) null,
                                    v -> isThrow ? concatException(isThrow) : "match null")
                            .when("abcd",
                                    v -> "match abcd")
                            .with("abcd1",
                                    v -> isThrow ? concatException(isThrow) : "match abcd1")
                            .with("abcd123",
                                    v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                            .with("abcde123.$fGHIj",
                                    v -> !isThrow ? ioException(isMatch, "IOException...match: abcde123.$fGHIj") : "ignore case match")
                            .orElse(v -> "no match")
            );

            assertNull(matchRes1);
        }

        @Test
        @DisplayName("with(boolean) 分支 lambda 抛 IOException：从 match 链直接传播（不被包装）")
        public void testStringValueAndThrow6() {
            String str = "aBcdE123.$fGHIj";
            boolean isThrow = false;
            boolean isMatch = true;
            // ignore case match
            final String[] holder = new String[1];
            IOException e = assertThrows(IOException.class, () -> holder[0] = match(str, IGNORECASE)
                    .with((String) null,
                            v -> isThrow ? concatException(isThrow) : "match null")
                    .when("abcd",
                            v -> "match abcd")
                    .with("abcd1",
                            v -> isThrow ? concatException(isThrow) : "match abcd1")
                    .with("abcd123",
                            v -> isThrow ? ioException(isThrow, "IOException...") : "match abcd123")
                    .with(str.contains("H"),
                            v -> !isThrow ? ioException(isMatch, "IOException...str.contains(\"H\")") : "str.contains(\"H\")")
                    .orElse(v -> "no match"));

            assertEquals("IOException...str.contains(\"H\")", e.getMessage());
            assertNull(holder[0]);
        }
    }

    private String ioException(boolean isThrow, String s) throws IOException {
        if (isThrow) throw new IOException(s);
        else return null;
    }

    private String concatException(boolean isThrow) throws StringConcatException {
        if (isThrow) throw new StringConcatException("StringConcatException...");
        else return null;
    }

    private String xmlException(boolean isThrow) throws XMLStreamException {
        if (isThrow) throw new XMLStreamException("XMLStreamException...");
        else return null;
    }

    private String nullException(boolean isThrow) {
        if (isThrow) throw new NullPointerException("NullPointerException...");
        else return null;
    }
}

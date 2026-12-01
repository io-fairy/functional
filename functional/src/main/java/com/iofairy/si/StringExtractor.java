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
package com.iofairy.si;

import com.iofairy.top.S;
import com.iofairy.tuple.Tuple2;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.iofairy.except.UnexpectedParameterException;

import static com.iofairy.si.SIBase.*;

/**
 * Extracting expression from ${}
 *
 * @since 0.0.1
 */
public class StringExtractor {

    /**
     * Regex for extracting expression from ${}, but { or } can't be included in ${}.
     * Note: <code>.</code> does not match line breaks, so placeholders containing
     * newlines are not recognized by the simple parser (kept as plain text). <br>
     * 从 ${} 中提取表达式的正则，${} 内不能包含 { 或 }。
     * 注意：<code>.</code> 不匹配换行符，因此包含换行符的占位符不会被简单解析器识别（保持原文）。
     */
    private final static Pattern PATTERN = Pattern.compile("\\$\\{((?![{}]).)*}", Pattern.MULTILINE);
    /**
     * Maximum nesting depth of the template, prevents {@link StackOverflowError} on
     * pathological or malicious input with massive unclosed <code>${</code>. <br>
     * 模板最大嵌套深度，防止大量未闭合 <code>${</code> 的病态/恶意输入导致 {@link StackOverflowError}。
     *
     * @since 0.7.1
     */
    private final static int MAX_NESTING_DEPTH = 64;

    /**
     * Get String Tokens by ${}
     *
     * @param source 待插值的字符串
     * @return StringToken列表
     */
    public static List<StringToken> split(String source) {
        List<StringToken> sts = new ArrayList<>();
        final Matcher matcher = PATTERN.matcher(source);

        int startIndex = 0;
        while (matcher.find()) {
            String matchStr = matcher.group();
            int start = matcher.start();    // 起始字符位置
            int end = matcher.end();        // 结束字符+1 的位置

            if ($__.equals(matchStr)) {
                String strBefore$ = source.substring(startIndex, start);  // ${} 前面还未加入列表的字符串，如： abc${}，则 strBefore$ == "abc"
                sts.add(new StringToken(StringType.STRING, strBefore$ + $, strBefore$ + $__));
            } else {
                if (start != startIndex) {  // 不相等说明${}前面有一段字符串常量还未添加进列表
                    String value = source.substring(startIndex, start);
                    sts.add(new StringToken(StringType.STRING, value, value));
                }

                /*
                 如果 默认值 与 格式化pattern 同时出现，则默认值在前，格式化pattern在后，如：${date: 2025-01-01:~ yyyyMMdd}
                 */
                String strInBrace = matchStr.substring(2, matchStr.length() - 1);           // 获取${}中的内容
                List<String> segments = splitPipeline(strInBrace);                     // 管道切分：首段=变量段，其余段=过滤器段
                String firstSegment = segments.get(0);

                Tuple2<String, String> keyAndPattern = S.splitOnce(firstSegment, DATE_PATTERN_DELIMITER);
                Tuple2<String, String> keyDefault = S.splitOnce(keyAndPattern._1, DEFAULT_VALUE_DELIMITER);

                String pattern = S.isBlank(keyAndPattern._2) ? null : keyAndPattern._2;
                String originValue = keyDefault._2 == null ? matchStr : keyDefault._2;
                String defaultValue = keyDefault._2 == null ? null : keyDefault._2;
                StringToken st = new StringToken(StringType.VARIABLE, keyDefault._1, originValue, defaultValue, pattern);

                if (segments.size() > 1) {
                    List<FilterSpec> filters = new ArrayList<>(segments.size() - 1);
                    for (int i = 1; i < segments.size(); i++) {
                        filters.add(parseFilterSpec(segments.get(i)));
                    }
                    st.setFilters(filters);
                }
                sts.add(st);

            }
            startIndex = end;
        }

        if (startIndex < source.length()) {
            String value = source.substring(startIndex);
            sts.add(new StringToken(StringType.STRING, value, value));
        }

        return sts;
    }


    /**
     * Nested string interpolation tokenizer (recursive descent). <br>
     * The <code>: </code> default-value delimiter is part of the grammar: the parser produces the
     * key tokens and the default-value tokens directly, no post-hoc token merging/splitting. <br><br>
     * 嵌套字符串插值分词器（递归下降解析）。<br>
     * <code>: </code> 默认值分隔符属于语法的一部分：解析器直接产出 key 与默认值两组 token，
     * 无需事后合并/切分。
     *
     * @param source 原字符串
     * @return 分词后的列表（连续字符串已合并）
     * @throws UnexpectedParameterException 当嵌套深度超过上限（{@value #MAX_NESTING_DEPTH}）时抛出
     * @since 0.4.0
     */
    public static List<Object> nestedParse(String source) {
        PlaceholderContent content = new PlaceholderContent();
        parseContent(source, 0, content, 0, null);

        TokenSink sink = new TokenSink();
        flattenContent(content, null, sink, null);
        return sink.finish();
    }

    /**
     * Recursive-descent content parser: parses from <code>pos</code> until <code>}</code> (inside a
     * placeholder) or the end of the source (top level). Text is accumulated in a {@link TokenSink}
     * and flushed only at structural boundaries (<code>${</code>, <code>}</code>, <code>: </code>),
     * so no per-character String is created. <br>
     * Unclosed <code>${</code> degrades gracefully: the <code>${</code> and its inner content are
     * flattened back to plain text (closed inner placeholders are kept), identical to the old
     * unroll behavior. <br><br>
     * 递归下降内容解析器：从 pos 开始解析，占位符内部遇到 <code>}</code> 结束、顶层解析到字符串末尾结束。
     * 文本累积在 {@link TokenSink} 中，仅在结构性边界（<code>${</code>、<code>}</code>、<code>: </code>）
     * 才 flush 为完整字符串，不逐字符创建 String。<br>
     * 未闭合的 <code>${</code> 优雅降级：<code>${</code> 与其内部内容拍平还原为普通文本
     * （已闭合的内层占位符保留），与旧版回退行为完全一致。
     *
     * @param source     原字符串
     * @param pos        解析起始位置
     * @param content    当前占位符内容的解析中间结果（顶层时仅使用其 keySink）
     * @param depth      当前嵌套深度（顶层为 0）
     * @param parentNode 当前内容所属的占位符节点，顶层为 null
     * @return 解析结果（结束位置 + 是否遇到 <code>}</code> 闭合）
     * @throws UnexpectedParameterException 当嵌套深度超过上限（{@value #MAX_NESTING_DEPTH}）时抛出
     * @since 0.7.1
     */
    private static ParseResult parseContent(String source, int pos, PlaceholderContent content, int depth, NestedStringToken parentNode) {
        TokenSink sink = content.keySink;
        int length = source.length();
        while (pos < length) {
            int matchLen = match(source, pos, $__);

            if (matchLen > 0) {                     // ${} 转义为 $
                sink.append($);
                pos += matchLen;
                continue;
            }

            matchLen = match(source, pos, PREFIX);
            if (matchLen > 0) {                     // ${ 进入嵌套占位符
                final int newDepth = depth + 1;
                if (newDepth > MAX_NESTING_DEPTH) {
                    throw new UnexpectedParameterException("The nesting depth of the template `" + source + "` exceeds the maximum allowed depth (" + MAX_NESTING_DEPTH + ")! ");
                }

                NestedStringToken nst = new NestedStringToken(pos);
                PlaceholderContent inner = new PlaceholderContent();
                ParseResult r = parseContent(source, pos + matchLen, inner, newDepth, nst);
                if (r.closed) {                     // 已闭合：直接产出 key / defaultValue，无事后手术
                    fillClosedToken(nst, inner, r.pos - 1);
                    nst.parentNode = parentNode;
                    sink.addNested(nst);
                } else {                            // 未闭合："${" 及内部内容拍平还原为普通文本
                    flattenContent(inner, PREFIX, sink, parentNode);
                }
                pos = r.pos;
                continue;
            }

            char c = source.charAt(pos);
            if (depth > 0 && c == '}') {            // } 闭合当前占位符（顶层 } 是普通字符）
                return new ParseResult(pos + 1, true);
            }
            /*
             ": " 默认值分隔符（仅占位符内部生效，首次出现生效，其后均为默认值文本）
             */
            if (depth > 0 && c == ':' && !content.hasDefaultValue
                    && pos + 1 < length && source.charAt(pos + 1) == ' ') {
                content.hasDefaultValue = true;
                sink = content.defaultSink;
                pos += 2;
                continue;
            }
            sink.append(c);
            pos++;
        }
        return new ParseResult(pos, false);
    }

    /**
     * Flattens the placeholder content back to plain text and merges it into the target sink
     * (for unclosed <code>${</code> or the top level). The <code>: </code> delimiter is
     * reconstructed so the flattened text is identical to the original source. <br>
     * 将占位符内容拍平还原为普通文本并合并进目标 sink（用于未闭合的 <code>${</code> 或顶层）。
     * <code>: </code> 分隔符会被还原，保证拍平后的文本与原始字符串一致。
     *
     * @param content        占位符内容的解析中间结果
     * @param unclosedPrefix 拍平前追加的前缀（未闭合占位符传 <code>"${"</code>，顶层传 null）
     * @param targetSink     合并目标 sink
     * @param parentNode     拍平内容中已闭合占位符的父节点
     * @since 0.7.0
     */
    private static void flattenContent(PlaceholderContent content, String unclosedPrefix, TokenSink targetSink, NestedStringToken parentNode) {
        if (unclosedPrefix != null) targetSink.append(unclosedPrefix);
        appendTokens(content.keySink.finish(), targetSink, parentNode);
        if (content.hasDefaultValue) {
            targetSink.append(DEFAULT_VALUE_DELIMITER);
            appendTokens(content.defaultSink.finish(), targetSink, parentNode);
        }
    }

    /**
     * Appends the token list to the target sink: strings are appended to the text buffer
     * (merged with the surrounding text), nested placeholders are added as structural tokens. <br>
     * 将 token 列表追加到目标 sink：字符串追加进文本缓冲（与前后文本合并），
     * 嵌套占位符作为结构性 token 加入。
     *
     * @param tokens     token 列表
     * @param targetSink 合并目标 sink
     * @param parentNode 嵌套占位符的父节点
     * @since 0.7.0
     */
    private static void appendTokens(List<Object> tokens, TokenSink targetSink, NestedStringToken parentNode) {
        for (Object t : tokens) {
            if (t instanceof NestedStringToken) {
                ((NestedStringToken) t).parentNode = parentNode;
                targetSink.addNested((NestedStringToken) t);
            } else {
                targetSink.append((String) t);
            }
        }
    }

    /**
     * Fills the closed placeholder token from the parsed content: key tokens, default-value tokens
     * and the merged token list (with the <code>: </code> delimiter kept for reconstruction). <br>
     * 用解析完成的内容填充已闭合的占位符 token：key、默认值，以及合并后的 token 列表
     * （保留 <code>: </code> 分隔符以便还原）。
     *
     * @param nst      待填充的占位符 token
     * @param content  解析中间结果
     * @param endIndex <code>}</code> 在原字符串中的下标
     * @since 0.7.1
     */
    private static void fillClosedToken(NestedStringToken nst, PlaceholderContent content, int endIndex) {
        List<Object> keyTokens = content.keySink.finish();
        List<Object> defaultTokens = content.defaultSink.finish();
        /*
         `${a: }` 这类显式空默认值：保证 defaultValue 非空，插值时优先于缺失值策略
         */
        if (content.hasDefaultValue && defaultTokens.isEmpty()) defaultTokens.add("");

        nst.key.addAll(keyTokens);
        nst.tokens.addAll(keyTokens);
        if (content.hasDefaultValue) {
            nst.defaultValue.addAll(defaultTokens);
            nst.tokens.add(DEFAULT_VALUE_DELIMITER);
            nst.tokens.addAll(defaultTokens);
        }
        nst.endIndex = endIndex;
        nst.isClosed = true;
    }

    private static int match(String source, int start, String subStr) {
        int length = subStr.length();
        if (start + length > source.length()) {
            return 0;
        }
        for (int i = 0; i < length; i++) {
            if (source.charAt(start + i) != subStr.charAt(i)) {
                return 0;
            }
        }
        return length;
    }

    /**
     * Detects whether the template contains a REAL nested placeholder, i.e. a <code>${</code> appearing
     * inside an unclosed <code>${...}</code>. Used to decide whether the nested parser is really needed:
     * a template without real nesting is parsed by the simple parser, so that the pipeline syntax,
     * the {@code :~ } date pattern and filters keep working even when the nested mode is enabled globally.
     * <p>
     * NOTE: an unclosed <code>${</code> does NOT count as nesting (the depth stays at 1).
     * </p><br>
     * 检测模板中是否存在"真正的嵌套占位符"，即未闭合的 <code>${...}</code> 内部又出现了 <code>${</code>。
     * 用于判断是否真的需要嵌套解析器：无真正嵌套的模板改用简单解析器，
     * 从而保证全局开启嵌套模式后，管道语法、{@code :~ } 日期 pattern 与过滤器依然生效。<br>
     * 注意：未闭合的 <code>${</code> 不算嵌套（深度停留在 1）。
     *
     * @param source the template string. 模板字符串
     * @return {@code true} if a real nested placeholder exists
     * @since 0.7.0
     */
    static boolean containsNestedPlaceholder(String source) {
        int depth = 0;
        int pos = 0;
        int length = source.length();
        while (pos < length) {
            int matchLen = match(source, pos, PREFIX);
            if (matchLen > 0) {                     // 匹配到 ${：深度 +1
                pos += matchLen;
                depth++;
                if (depth >= 2) return true;        // 未闭合的 ${...} 内部又出现 ${ → 真嵌套
                continue;
            }
            if (depth > 0 && match(source, pos, SUFFIX) > 0) {
                depth--;                            // 匹配到 }：闭合一个 ${...
            }
            pos++;
        }
        return false;
    }

    /**
     * Whether the source contains a placeholder with a line break inside
     * (e.g. <code>${number\n}</code>). Such placeholders can only be recognized
     * by the nested parser (the simple parser's regex excludes line breaks), so
     * the values containing them should keep nested parsing for compatibility. <br>
     * 判断字符串中是否存在内部含换行符的占位符（如 <code>${number\n}</code>）。
     * 此类占位符只有嵌套解析器能识别（简单解析器的正则不匹配换行符），
     * 因此包含此类占位符的值应保持嵌套解析以兼容旧语义。
     *
     * @param source the string to check. 待检查的字符串
     * @return {@code true} if a placeholder containing a line break exists
     * @since 0.7.0
     */
    static boolean containsMultilinePlaceholder(String source) {
        int pos = 0;
        int length = source.length();
        while (pos < length) {
            int matchLen = match(source, pos, PREFIX);
            if (matchLen > 0) {                     // 匹配到 ${：进入占位符内部
                pos += matchLen;
                boolean hasLineBreak = false;
                while (pos < length) {
                    char c = source.charAt(pos);
                    if (c == '}') {                 // 占位符闭合
                        if (hasLineBreak) return true;
                        break;
                    }
                    if (c == '{') break;            // 占位符内出现 {：跳出（两个解析器均无法识别）
                    if (c == '\n') hasLineBreak = true;
                    pos++;
                }
                continue;
            }
            pos++;
        }
        return false;
    }

    /**
     * Splits the content inside <code>${...}</code> into pipeline segments by the delimiter
     * <code>" | "</code> (spaces around the pipe are mandatory).
     *
     * <p>
     * Rules: <br>
     * 1. The delimiter is {@code " | "} — a {@code |} without surrounding spaces is a plain character; <br>
     * 2. {@code ||} is escaped to a literal {@code |}; <br>
     * 3. Content inside single quotes is not split (quote-aware). <br>
     * </p>
     * <p>
     * 按 {@code " | "}（管道符前后强制空格）将 <code>${...}</code> 内的内容切分为管道段。<br>
     * <b>规则：</b><br>
     * 1. 分隔符为 {@code " | "}，前后无空格的 {@code |} 是普通字符；<br>
     * 2. {@code ||} 转义为字面 {@code |}；<br>
     * 3. 单引号内的内容不参与切分。
     *
     * @param inner the content inside <code>${...}</code>
     * @return pipeline segments, the first one is the variable segment
     * @since 0.7.0
     */
    static List<String> splitPipeline(String inner) {
        List<String> segments = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        char quote = 0;
        int i = 0;
        int len = inner.length();
        while (i < len) {
            char c = inner.charAt(i);
            if (quote != 0) {                       // 引号内：原样累积
                cur.append(c);
                if (c == quote) quote = 0;
                i++;
                continue;
            }
            if (c == '\'') {                        // 引号开始
                quote = c;
                cur.append(c);
                i++;
                continue;
            }
            if (c == '|') {
                if (i + 1 < len && inner.charAt(i + 1) == '|') {    // "||" 转义为字面 |
                    cur.append('|');
                    i += 2;
                    continue;
                }
                // " | " 分隔符：| 前是空格（段尾）且 | 后是空格
                if (i + 1 < len && inner.charAt(i + 1) == ' ' && cur.length() > 0 && cur.charAt(cur.length() - 1) == ' ') {
                    int last = cur.length();        // | 前的连续空格属于分隔符，从段尾移除

                    while (last > 0 && cur.charAt(last - 1) == ' ') last--;

                    segments.add(cur.substring(0, last));
                    cur = new StringBuilder();
                    i++;                            // 跳过 |

                    while (i < len && inner.charAt(i) == ' ') i++;   // 跳过 | 后的连续空格

                    continue;
                }
                cur.append(c);                      // 无空格的 | 是普通字符
                i++;
                continue;
            }
            cur.append(c);
            i++;
        }
        segments.add(cur.toString());
        return segments;
    }

    /**
     * Parses a filter segment (the 2nd and later pipeline segments) to a {@link FilterSpec}.
     * <p>
     * e.g. {@code upper} / {@code num('#,##0.00')} / {@code replace('a', 'b')}. Quoting is optional:
     * an unquoted argument ends at <code>,</code> or <code>)</code>. Arguments cannot be escaped or nested.
     * </p> <br>
     * 将过滤器段（第 2 段及之后的管道段）解析为 {@link FilterSpec}。<br>
     * 引号可选：裸参数以 <code>,</code> 或 <code>)</code> 结束。参数不支持转义与嵌套。
     *
     * @param segment the filter segment
     * @return the FilterSpec
     * @throws UnexpectedParameterException when the segment is malformed (empty filter name, missing closing
     *                                      parenthesis, unterminated quote, missing comma between quoted arguments)
     * @since 0.7.0
     */
    static FilterSpec parseFilterSpec(String segment) {
        String s = segment.trim();
        if (s.isEmpty()) {
            throw new UnexpectedParameterException("The filter name in the pipeline syntax cannot be empty, the filter segment is: `" + segment + "`! ");
        }
        int lp = s.indexOf('(');
        if (lp == -1) return new FilterSpec(s);
        if (!s.endsWith(")")) {
            throw new UnexpectedParameterException("The filter segment `" + s + "` must end with `)` when it has arguments! ");
        }
        String name = s.substring(0, lp).trim();
        if (name.isEmpty()) {
            throw new UnexpectedParameterException("The filter name in the pipeline syntax cannot be empty, the filter segment is: `" + s + "`! ");
        }
        String body = s.substring(lp + 1, s.length() - 1);
        return new FilterSpec(name, parseFilterArgs(body, s));
    }

    /**
     * Parses the arguments inside the parentheses of a filter segment. <br>
     * 解析过滤器段括号内的参数。
     * <p>
     * Rules: comma-separated; a single-quoted argument is kept as-is (no escaping); quoting is optional;
     * an empty argument after an explicit comma is an empty string argument. <br>
     * 规则：逗号分隔；单引号参数原样保留（不支持转义）；引号可选；显式逗号后的空参数为空字符串参数。
     * </p>
     *
     * @param body    the content between the parentheses
     * @param segment the whole filter segment (for error messages)
     * @return the argument list
     * @throws UnexpectedParameterException when the arguments are malformed (unterminated quote, missing comma)
     * @since 0.7.0
     */
    private static List<String> parseFilterArgs(String body, String segment) {
        List<String> args = new ArrayList<>();
        if (body.trim().isEmpty()) return args;

        StringBuilder cur = new StringBuilder();
        char quote = 0;
        boolean argDone = false;    // 引号参数闭合后，等待逗号分隔符
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (quote != 0) {                       // 引号内：原样累积
                if (c == quote) {
                    quote = 0;
                    args.add(cur.toString());
                    cur = new StringBuilder();
                    argDone = true;
                } else {
                    cur.append(c);
                }
                continue;
            }
            if (c == '\'') {
                if (argDone) {
                    throw new UnexpectedParameterException("The filter segment `" + segment + "` expects a `,` between arguments! ");
                }
                if (cur.toString().trim().isEmpty()) cur.setLength(0);   // 引号前的空白不并入引号参数
                quote = c;                          // 引号开始
                continue;
            }
            if (argDone) {                          // 引号闭合后：只等待逗号，其余字符（空白）忽略
                if (c == ',') {
                    argDone = false;
                    cur = new StringBuilder();
                }
                continue;
            }
            if (c == ',') {
                args.add(cur.toString().trim());
                cur = new StringBuilder();
                continue;
            }
            cur.append(c);
        }

        if (quote != 0) {
            throw new UnexpectedParameterException("The filter segment `" + segment + "` contains an unterminated quote! ");
        }
        if (!argDone) {
            args.add(cur.toString().trim());
        }
        return args;
    }



    /*###################################################################################
     ************************************************************************************
     ------------------------------------------------------------------------------------
     *********************             内部类 inner class            *********************
     ------------------------------------------------------------------------------------
     ************************************************************************************
     ###################################################################################*/

    /**
     * Recursive-descent parsing result. <br>
     * 递归下降解析结果。
     *
     * @since 0.7.1
     */
    private static final class ParseResult {
        /**
         * 解析结束位置（闭合时为 <code>}</code> 之后的下标，未闭合时为字符串长度）
         */
        final int pos;
        /**
         * 是否遇到 <code>}</code> 闭合
         */
        final boolean closed;

        ParseResult(int pos, boolean closed) {
            this.pos = pos;
            this.closed = closed;
        }
    }

    /**
     * Parsed intermediate result of a placeholder content: tokens before <code>: </code> form the
     * key, tokens after it form the default value. <br>
     * 占位符内容的解析中间结果：<code>: </code> 之前的 token 为 key，之后的 token 为默认值。
     *
     * @since 0.7.1
     */
    private static final class PlaceholderContent {
        /**
         * key 部分（<code>: </code> 之前）
         */
        final TokenSink keySink = new TokenSink();
        /**
         * 默认值部分（<code>: </code> 之后）
         */
        final TokenSink defaultSink = new TokenSink();
        /**
         * 是否出现了 <code>: </code> 默认值分隔符
         */
        boolean hasDefaultValue;
    }

    /**
     * Token accumulator: text is buffered in a {@link StringBuilder} and flushed as a whole string
     * only at structural boundaries, avoiding per-character String allocations. <br>
     * token 累积器：文本先缓冲在 {@link StringBuilder} 中，仅在结构性边界才整体 flush 为字符串，
     * 避免逐字符创建 String 对象。
     *
     * @since 0.7.1
     */
    private static final class TokenSink {
        private final StringBuilder sb = new StringBuilder();
        private final List<Object> tokens = new ArrayList<>();

        void append(char c) {
            sb.append(c);
        }

        void append(String s) {
            sb.append(s);
        }

        /**
         * 添加嵌套占位符 token（结构性边界：先 flush 缓冲文本再追加）
         *
         * @param nst 嵌套占位符 token
         */
        void addNested(NestedStringToken nst) {
            flush();
            tokens.add(nst);
        }

        /**
         * 结束累积：flush 剩余文本并返回 token 列表
         *
         * @return token 列表
         */
        List<Object> finish() {
            flush();
            return tokens;
        }

        private void flush() {
            if (sb.length() > 0) {
                tokens.add(sb.toString());
                sb.setLength(0);
            }
        }
    }

}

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
import static com.iofairy.validator.Preconditions.*;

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
     * 嵌套字符串插值分词器
     *
     * @param source 原字符串
     * @return 分词后的列表
     * @since 0.4.0
     */
    public static List<Object> nestedParse(String source) {
        LinkedList<Object> tokens = new LinkedList<>();
        nestedParse(source, tokens);
        return tokens;
    }

    /**
     * 嵌套字符串插值分词器
     *
     * @param source 原字符串
     * @param tokens 分词后的列表
     * @return 分词后的列表
     * @since 0.4.0
     */
    private static int nestedParse(String source, LinkedList<Object> tokens) {
        NestedStringToken currentNst = null;

        int pos = 0;
        int length = source.length();
        while (pos < length) {
            int matchLen = match(source, pos, $__);

            if (matchLen == 0) {                // 当前不是 ${} 字符串
                matchLen = match(source, pos, PREFIX);
                if (matchLen == 0) {            // 当前不是 ${ 字符串
                    if (currentNst == null) {
                        addToken(tokens, source.charAt(pos) + "");
                        pos++;
                    } else {
                        matchLen = match(source, pos, SUFFIX);
                        if (matchLen == 0) {    // 当前不是 } 字符串
                            currentNst.addToken(source.charAt(pos) + "");
                            pos++;
                        } else {                // 匹配到 } 字符串
                            currentNst.isClosed = true;
                            currentNst.endIndex = pos;
                            currentNst.mergeAndSplitTokens();

                            currentNst = currentNst.parentNode;
                            pos += matchLen;
                        }
                    }
                } else {        // 匹配到 ${ 字符串
                    NestedStringToken nst = new NestedStringToken(pos);
                    pos += matchLen;
                    if (currentNst == null) {
                        tokens.add(nst);
                    } else {
                        currentNst.addToken(nst);
                    }
                    currentNst = nst;
                }

            } else {            // 匹配到 ${} 字符串
                pos += matchLen;
                if (currentNst == null) {
                    addToken(tokens, $);
                } else {
                    currentNst.addToken($);
                }
            }
        }

        // 检查最后一个 NestedStringToken 是否未封闭
        while (currentNst != null) {
            currentNst.tokens.addFirst(PREFIX);
            NestedStringToken parentNode = currentNst.parentNode;
            if (parentNode == null) {
                tokens.remove(currentNst);
                addTokens(tokens, currentNst.tokens);
                currentNst = parentNode;
                break;
            } else {
                parentNode.removeToken(currentNst);
                parentNode.addTokens(currentNst.tokens);
            }
            currentNst = parentNode;
        }

        mergeTokens(tokens);

        return pos;
    }

    /**
     * 合并Token<br>
     * 注：会改变传入的List
     *
     * @param tokens tokens
     */
    private static void mergeTokens(LinkedList<Object> tokens) {
        LinkedList<Object> newTokens = new LinkedList<>();
        Iterator<Object> iter = tokens.iterator();
        StringBuilder sb = new StringBuilder();
        int count = 0;
        while (iter.hasNext()) {
            Object next = iter.next();
            if (next instanceof String) {
                sb.append(next);
            } else {
                if (count != 0) newTokens.add(sb.toString());

                newTokens.add(next);
                sb = new StringBuilder();
            }
            count++;
        }

        if (sb.length() > 0) newTokens.add(sb.toString());

        tokens.clear();
        tokens.addAll(newTokens);
    }

    private static void addTokens(LinkedList<Object> tokens, LinkedList<Object> subTokens) {
        for (Object subToken : subTokens) {
            if (subToken instanceof NestedStringToken) {
                ((NestedStringToken) subToken).parentNode = null;
            }
            tokens.add(subToken);
        }
    }

    private static void addToken(LinkedList<Object> tokens, String token) {
        tokens.add(token);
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
     * </p><br>
     *
     * 按 {@code " | "}（管道符前后强制空格）将 <code>${...}</code> 内的内容切分为管道段。<br>
     * <b>规则：</b><br>
     *   1. 分隔符为 {@code " | "}，前后无空格的 {@code |} 是普通字符；<br>
     *   2. {@code ||} 转义为字面 {@code |}；<br>
     *   3. 单引号内的内容不参与切分。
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
        checkUnexpectedParameter(s.isEmpty(), "The filter name in the pipeline syntax cannot be empty, the filter segment is: `${?}`! ", segment);
        int lp = s.indexOf('(');
        if (lp == -1) return new FilterSpec(s);
        checkUnexpectedParameter(!s.endsWith(")"), "The filter segment `${?}` must end with `)` when it has arguments! ", s);
        String name = s.substring(0, lp).trim();
        checkUnexpectedParameter(name.isEmpty(), "The filter name in the pipeline syntax cannot be empty, the filter segment is: `${?}`! ", s);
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
                checkUnexpectedParameter(argDone, "The filter segment `${?}` expects a `,` between arguments! ", segment);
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
        checkUnexpectedParameter(quote != 0, "The filter segment `${?}` contains an unterminated quote! ", segment);
        if (!argDone) {
            args.add(cur.toString().trim());
        }
        return args;
    }

}

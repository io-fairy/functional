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

import com.iofairy.except.FilterConvertException;
import com.iofairy.except.UnexpectedParameterException;
import com.iofairy.time.DateTime;
import com.iofairy.top.S;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.text.DecimalFormat;
import java.util.Collections;
import java.util.Currency;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Built-in filters for pipeline syntax of string interpolation.
 *
 * <p>
 * All built-in filters are registered in the global filter table of {@link SI} by default.
 * Users can override a built-in filter by registering a filter with the same name.
 * </p>
 * <p>
 * Conversion filters ({@code dt}, {@code num}, {@code currency}) throw {@link FilterConvertException}
 * when the value cannot be converted, and the filter chain decides to re-throw it (strict mode) or
 * pass the original value as-is (lenient mode, the default), according to
 * {@code enableFilterConvertException}. <br><br>
 * 字符串插值（管道语法）的内置过滤器。<br>
 * 所有内置过滤器默认注册在 {@link SI} 的全局过滤器表中。用户可以通过注册同名过滤器来覆盖内置过滤器。<br>
 * 转换型过滤器（{@code dt}、{@code num}、{@code currency}）在值无法转换时抛出 {@link FilterConvertException}，
 * 过滤器链根据 {@code enableFilterConvertException} 决定将其重新抛出（严格模式），
 * 还是按原样传递原始值（宽容模式，默认）。
 * </p>
 *
 * @since 0.7.0
 */
class SIFilters {

    /**
     * Deterministic currency symbol table (does NOT drift with the runtime Locale). <br>
     * 确定性的币种符号表（不随运行环境的 Locale 漂移）。
     * <p>
     * NOTE: The symbols of {@code SAR} (U+20C1, Unicode 17.0) and {@code AED} (U+20C3, Unicode 18.0)
     * are newly encoded code points, and may be rendered as a box (tofu) in older fonts or consoles. <br>
     * 注意：{@code SAR}（U+20C1，Unicode 17.0）与 {@code AED}（U+20C3，Unicode 18.0）的符号为新收录的码位，
     * 在较旧的字体或控制台中可能显示为方框。
     * </p>
     */
    private static final Map<String, String> CURRENCY_SYMBOLS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("CNY", "¥");      // Chinese Yuan 人民币
        m.put("HKD", "HK$");    // Hong Kong Dollar 港元（中国香港）
        m.put("MOP", "MOP$");   // Macanese Pataca 澳门元（中国澳门）
        m.put("TWD", "NT$");    // New Taiwan Dollar 新台币（中国台湾）
        m.put("USD", "$");      // US Dollar 美元
        m.put("EUR", "€");      // Euro 欧元
        m.put("GBP", "£");      // British Pound 英镑
        m.put("JPY", "¥");      // Japanese Yen 日元
        m.put("KRW", "₩");      // South Korean Won 韩元
        m.put("SGD", "S$");     // Singapore Dollar 新加坡元
        m.put("AUD", "A$");     // Australian Dollar 澳大利亚元
        m.put("NZD", "NZ$");    // New Zealand Dollar 新西兰元
        m.put("CAD", "C$");     // Canadian Dollar 加拿大元
        m.put("CHF", "CHF");    // Swiss Franc 瑞士法郎
        m.put("RUB", "₽");      // Russian Ruble 俄罗斯卢布
        m.put("INR", "₹");      // Indian Rupee 印度卢比
        m.put("THB", "฿");      // Thai Baht 泰铢
        m.put("VND", "₫");      // Vietnamese Dong 越南盾
        m.put("SAR", "⃁");      // Saudi Riyal 沙特里亚尔 (U+20C1, Unicode 17.0)
        m.put("AED", "⃃");      // UAE Dirham 阿联酋迪拉姆 (U+20C3, Unicode 18.0)
        CURRENCY_SYMBOLS = Collections.unmodifiableMap(m);
    }

    /**
     * Creates a new modifiable map containing all built-in filters,
     * used to initialize the global filter table of {@link SI}. <br>
     * 创建包含所有内置过滤器的可修改 Map，用于初始化 {@link SI} 的全局过滤器表。
     *
     * @return a new map with all built-in filters
     */
    static Map<String, SIFilter> builtinFilters() {
        Map<String, SIFilter> m = new LinkedHashMap<>();

        /* ===== Formatting 格式化类 ===== */
        m.put("dt", SIFilters::dt);
        m.put("num", SIFilters::num);
        m.put("currency", SIFilters::currency);

        /* ===== String processing 字符串加工类 ===== */
        m.put("upper", (v, args) -> v.toString().toUpperCase(Locale.ROOT));
        m.put("lower", (v, args) -> v.toString().toLowerCase(Locale.ROOT));
        m.put("trim", (v, args) -> v.toString().trim());
        m.put("cap", (v, args) -> S.cap(v.toString()));
        m.put("decap", (v, args) -> S.decap(v.toString()));
        m.put("substr", SIFilters::substr);
        m.put("padLeft", SIFilters::padLeft);
        m.put("padRight", SIFilters::padRight);
        m.put("abbr", SIFilters::abbr);
        m.put("replace", SIFilters::replace);
        m.put("mask", SIFilters::mask);

        /* ===== Encoding 编码类 ===== */
        m.put("url", (v, args) -> urlEncode(v));

        return m;
    }

    /* ==================================================================================
     * Implementations 过滤器实现
     * ================================================================================== */

    /**
     * {@code dt(pattern)}: converts the value to a date/time and formats it with the pattern. <br>
     * 将值转换为日期时间，并按 pattern 格式化。
     *
     * @param value the value to be converted and formatted, e.g. a {@link DateTime} or a date-like string
     *              待转换与格式化的值，如 {@link DateTime} 或日期样式的字符串
     * @param args  filter arguments, {@code args.get(0)} is the format pattern
     *              过滤器参数，{@code args.get(0)} 为格式化 pattern
     * @return the formatted date/time string
     * 格式化后的日期时间字符串
     * @throws UnexpectedParameterException if no pattern argument is provided
     *                                      未提供 pattern 参数时抛出
     */
    private static Object dt(Object value, List<String> args) {
        if (args.isEmpty()) {
            throw new UnexpectedParameterException("The filter `dt` requires a pattern argument, e.g. ${... | dt('yyyy/MM/dd')}! ");
        }
        return formatDT(value, args.get(0));
    }

    /**
     * Converts the value to a date/time via {@link DateTime#of(Object)} (smart conversion) and formats it.
     * Throws {@link FilterConvertException} when the conversion fails. <br>
     * 通过 {@link DateTime#of(Object)} 智能转换日期时间并格式化，转换失败时抛出 {@link FilterConvertException}。
     *
     * @param value   the value to be converted and formatted
     *                待转换与格式化的值
     * @param pattern the format pattern
     *                格式化 pattern
     * @return the formatted date/time string
     * 格式化后的日期时间字符串
     * @throws FilterConvertException if the value cannot be converted to a date/time
     *                                值无法转换为日期时间时抛出
     */
    static Object formatDT(Object value, String pattern) {
        try {
            return DateTime.of(value).format(pattern);
        } catch (RuntimeException e) {
            throw new FilterConvertException(e, "The value `" + value + "` cannot be converted to a date/time by the filter `dt`! ");
        }
    }

    /**
     * {@code num([pattern])}: converts the value to a number and formats it with the pattern (default: {@code #.##}). <br>
     * 将值转换为数字，并按 pattern 格式化（默认 pattern：{@code #.##}）。
     *
     * @param value the value to be converted to a number and formatted
     *              待转换为数字并格式化的值
     * @param args  filter arguments, {@code args.get(0)} is the optional format pattern
     *              过滤器参数，{@code args.get(0)} 为可选的格式化 pattern
     * @return the formatted number string
     * 格式化后的数字字符串
     * @throws FilterConvertException if the value cannot be converted to a number
     *                                值无法转换为数字时抛出
     */
    private static Object num(Object value, List<String> args) {
        Number number = toNumber(value);
        String pattern = args.isEmpty() ? "#.##" : args.get(0);
        return S.format(number, pattern);
    }

    /**
     * {@code currency([currencyCode[, fractionDigits]])}: formats the value as a currency amount.
     * The default currency code is {@code CNY}. <br>
     * 将值格式化为货币金额，默认币种为 {@code CNY}。
     * <p><b>Examples:</b>
     * <blockquote><pre>{@code
     * ${amount | currency}             // ¥1,234.56
     * ${amount | currency('USD')}      // $1,234.56
     * ${amount | currency('JPY')}      // ¥123,457 (0 fraction digits by ISO 4217)
     * ${amount | currency('USD', 0)}   // $1,235 (explicit fraction digits)
     * }</pre></blockquote>
     *
     * @param value the value to be formatted as a currency amount
     *              待格式化为货币金额的值
     * @param args  filter arguments: {@code args.get(0)} is the optional currency code,
     *              {@code args.get(1)} is the optional number of fraction digits
     *              过滤器参数：{@code args.get(0)} 为可选的币种代码，{@code args.get(1)} 为可选的小数位数
     * @return the formatted currency amount string
     * 格式化后的货币金额字符串
     * @throws FilterConvertException       if the value cannot be converted to a number
     *                                      值无法转换为数字时抛出
     * @throws UnexpectedParameterException if the currency code is unknown
     *                                      币种代码无法识别时抛出
     */
    private static Object currency(Object value, List<String> args) {
        Number number = toNumber(value);

        String currencyCode = args.isEmpty() ? "CNY" : args.get(0).trim().toUpperCase(Locale.ROOT);
        String symbol = CURRENCY_SYMBOLS.get(currencyCode);
        if (symbol == null) {
            throw new UnexpectedParameterException("Unknown currency code `" + currencyCode + "` in the filter `currency`! ");
        }

        int digits;
        if (args.size() >= 2) {
            digits = parseIntArg(args.get(1), "currency");
        } else {
            try {
                digits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
                if (digits < 0) digits = 2;
            } catch (IllegalArgumentException e) {
                digits = 2;
            }
        }

        StringBuilder pattern = new StringBuilder(symbol).append("#,##0");
        if (digits > 0) {
            pattern.append('.');
            for (int i = 0; i < digits; i++) pattern.append('0');
        }
        DecimalFormat df = new DecimalFormat(pattern.toString());
        return df.format(number);
    }

    /**
     * {@code substr(start[, end])}: returns a substring, negative indexes are supported,
     * indexes out of range are clamped. <br>
     * 截取子串，支持负索引，越界索引自动收敛到合法范围。
     *
     * @param value the string value to be substrtracted
     *              待截取的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the start index,
     *              {@code args.get(1)} is the optional end index
     *              过滤器参数：{@code args.get(0)} 为起始索引，{@code args.get(1)} 为可选的结束索引
     * @return the substring
     * 截取出的子串
     * @throws UnexpectedParameterException if no start index is provided
     *                                      未提供起始索引时抛出
     */
    private static Object substr(Object value, List<String> args) {
        if (args.isEmpty()) {
            throw new UnexpectedParameterException("The filter `substr` requires at least a start argument, e.g. ${... | substr(0, 8)}! ");
        }
        String s = value.toString();
        int start = parseIntArg(args.get(0), "substr");
        int end = args.size() >= 2 ? parseIntArg(args.get(1), "substr") : s.length();
        return S.substr(s, start, end);
    }

    /**
     * {@code padLeft(length[, padChar])}: pads the value on the left to the given length (default pad char: space). <br>
     * 左侧填充至指定长度（默认填充空格）。
     *
     * @param value the string value to be padded
     *              待填充的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the target length,
     *              {@code args.get(1)} is the optional pad character
     *              过滤器参数：{@code args.get(0)} 为目标长度，{@code args.get(1)} 为可选的填充字符
     * @return the padded string
     * 填充后的字符串
     * @throws UnexpectedParameterException if no length argument is provided
     *                                      未提供长度参数时抛出
     */
    private static Object padLeft(Object value, List<String> args) {
        if (args.isEmpty()) {
            throw new UnexpectedParameterException("The filter `padLeft` requires a length argument, e.g. ${... | padLeft(12, '0')}! ");
        }
        int length = parseIntArg(args.get(0), "padLeft");
        char padChar = args.size() >= 2 ? charArg(args.get(1), "padLeft") : ' ';
        return S.padLeft(value.toString(), padChar, length);
    }

    /**
     * {@code padRight(length[, padChar])}: pads the value on the right to the given length (default pad char: space). <br>
     * 右侧填充至指定长度（默认填充空格）。
     *
     * @param value the string value to be padded
     *              待填充的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the target length,
     *              {@code args.get(1)} is the optional pad character
     *              过滤器参数：{@code args.get(0)} 为目标长度，{@code args.get(1)} 为可选的填充字符
     * @return the padded string
     * 填充后的字符串
     * @throws UnexpectedParameterException if no length argument is provided
     *                                      未提供长度参数时抛出
     */
    private static Object padRight(Object value, List<String> args) {
        if (args.isEmpty()) {
            throw new UnexpectedParameterException("The filter `padRight` requires a length argument, e.g. ${... | padRight(12, '0')}! ");
        }
        int length = parseIntArg(args.get(0), "padRight");
        char padChar = args.size() >= 2 ? charArg(args.get(1), "padRight") : ' ';
        return S.padRight(value.toString(), padChar, length);
    }

    /**
     * {@code abbr(maxLen[, ellipsis])}: abbreviates the value with the ellipsis ({@code "..."} by default)
     * in the middle when it exceeds the max length, keeping both the head and the tail visible;
     * the total length (including the ellipsis) is exactly {@code maxLen}. <br>
     * 超长时在中间追加省略符（默认 {@code "..."}），头尾均保留可见，总长度（含省略符）正好为 {@code maxLen}。
     *
     * @param value the string value to be abbreviated
     *              待缩略的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the max length,
     *              {@code args.get(1)} is the optional ellipsis
     *              过滤器参数：{@code args.get(0)} 为最大长度，{@code args.get(1)} 为可选的省略符
     * @return the abbreviated string, or the original string if not longer than {@code maxLen}
     * 缩略后的字符串；不超过 {@code maxLen} 时返回原字符串
     * @throws UnexpectedParameterException if no maxLen argument is provided, or more than 2 arguments are given
     *                                      未提供 maxLen 参数或提供了超过 2 个参数时抛出
     */
    private static Object abbr(Object value, List<String> args) {
        if (args.isEmpty()) {
            throw new UnexpectedParameterException("The filter `abbr` requires a maxLen argument, e.g. ${... | abbr(20)}! ");
        }
        if (args.size() > 2) {
            throw new UnexpectedParameterException("The filter `abbr` accepts at most 2 arguments (maxLen, ellipsis), e.g. ${... | abbr(20, '…')}! ");
        }
        if (args.size() == 1) return S.abbr(value.toString(), parseIntArg(args.get(0), "abbr"));
        return S.abbr(value.toString(), parseIntArg(args.get(0), "abbr"), args.get(1));
    }

    /**
     * {@code replace(old, new)}: replaces each substring with the new one. <br>
     * 替换所有匹配的子串。
     *
     * @param value the string value to be replaced
     *              待替换的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the old substring,
     *              {@code args.get(1)} is the new substring
     *              过滤器参数：{@code args.get(0)} 为旧子串，{@code args.get(1)} 为新子串
     * @return the string with all occurrences replaced
     * 替换所有匹配项后的字符串
     * @throws UnexpectedParameterException if fewer than 2 arguments are provided
     *                                      提供的参数少于 2 个时抛出
     */
    private static Object replace(Object value, List<String> args) {
        if (args.size() < 2) {
            throw new UnexpectedParameterException("The filter `replace` requires 2 arguments, e.g. ${... | replace('a', 'b')}! ");
        }
        return value.toString().replace(args.get(0), args.get(1));
    }

    /**
     * {@code mask(headKeep, tailKeep[, maskChar])}: masks the middle part of the value, keeping the
     * specified number of leading and trailing characters. <br>
     * 对值的中间部分打码，保留头部与尾部指定个数的字符。
     *
     * @param value the string value to be masked
     *              待打码的字符串值
     * @param args  filter arguments: {@code args.get(0)} is the number of leading characters to keep,
     *              {@code args.get(1)} is the number of trailing characters to keep,
     *              {@code args.get(2)} is the optional mask character
     *              过滤器参数：{@code args.get(0)} 为保留的头部字符个数，{@code args.get(1)} 为保留的尾部字符个数，
     *              {@code args.get(2)} 为可选的打码字符
     * @return the masked string
     * 打码后的字符串
     * @throws UnexpectedParameterException if fewer than 2 arguments are provided
     *                                      提供的参数少于 2 个时抛出
     */
    private static Object mask(Object value, List<String> args) {
        if (args.size() < 2) {
            throw new UnexpectedParameterException("The filter `mask` requires at least 2 arguments, e.g. ${... | mask(3, 4)}! ");
        }
        int headKeep = parseIntArg(args.get(0), "mask");
        int tailKeep = parseIntArg(args.get(1), "mask");
        if (args.size() >= 3) {
            char maskChar = charArg(args.get(2), "mask");
            return S.mask(value.toString(), headKeep, tailKeep, maskChar);
        }
        return S.mask(value.toString(), headKeep, tailKeep);
    }

    /**
     * {@code url}: URL-encodes the value with UTF-8. <br>
     * 对值进行 URL 编码（UTF-8）。
     *
     * @param value the string value to be URL-encoded
     *              待 URL 编码的字符串值
     * @return the URL-encoded string
     * URL 编码后的字符串
     */
    private static Object urlEncode(Object value) {
        try {
            return URLEncoder.encode(value.toString(), "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            // UTF-8 is always supported. UTF-8 总是支持的
            throw new IllegalStateException(e);
        }
    }

    /* ==================================================================================
     * Helpers 辅助方法
     * ================================================================================== */

    /**
     * Converts the value to a {@link Number} ({@code Number} as-is, otherwise parses as a
     * {@link BigDecimal}). Throws {@link FilterConvertException} on failure. <br>
     * 将值转换为 {@link Number}（{@code Number} 原样返回，否则按 {@link BigDecimal} 解析），
     * 失败时抛出 {@link FilterConvertException}。
     *
     * @param value the value to be converted to a number
     *              待转换为数字的值
     * @return the converted {@link Number}
     * 转换后的 {@link Number}
     * @throws FilterConvertException if the value cannot be parsed as a number
     *                                值无法解析为数字时抛出
     */
    private static Number toNumber(Object value) {
        if (value instanceof Number) return (Number) value;
        try {
            return new BigDecimal(value.toString().trim());
        } catch (NumberFormatException e) {
            throw new FilterConvertException(e, "The value `" + value + "` cannot be converted to a number! ");
        }
    }

    /**
     * Parses the filter argument to an int. Throws {@link UnexpectedParameterException} on failure. <br>
     * 将过滤器参数解析为 int，失败时抛出 {@link UnexpectedParameterException}。
     *
     * @param arg        the filter argument to be parsed
     *                   待解析的过滤器参数
     * @param filterName the filter name, used in the error message
     *                   过滤器名称，用于错误消息
     * @return the parsed int value
     * 解析后的 int 值
     * @throws UnexpectedParameterException if the argument cannot be converted to an integer
     *                                      参数无法转换为整数时抛出
     */
    private static int parseIntArg(String arg, String filterName) {
        try {
            return Integer.parseInt(arg.trim());
        } catch (NumberFormatException e) {
            throw new UnexpectedParameterException(e, "The argument `" + arg + "` of the filter `" + filterName + "` cannot be converted to an integer! ");
        }
    }

    /**
     * Parses the filter argument to a char (the argument must be exactly one character).
     * Throws {@link UnexpectedParameterException} on failure. <br>
     * 将过滤器参数解析为 char（参数必须恰好为一个字符），失败时抛出 {@link UnexpectedParameterException}。
     *
     * @param arg        the filter argument to be parsed
     *                   待解析的过滤器参数
     * @param filterName the filter name, used in the error message
     *                   过滤器名称，用于错误消息
     * @return the parsed char value
     * 解析后的 char 值
     * @throws UnexpectedParameterException if the argument is not exactly one character
     *                                      参数不是一个字符时抛出
     */
    private static char charArg(String arg, String filterName) {
        if (arg.length() != 1) {
            throw new UnexpectedParameterException("The argument `" + arg + "` of the filter `" + filterName + "` must be exactly one character! ");
        }
        return arg.charAt(0);
    }

}

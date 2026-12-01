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

import com.iofairy.except.CircularReferencesException;
import com.iofairy.except.FilterConvertException;
import com.iofairy.except.UndefinedFilterException;
import com.iofairy.except.UndefinedVariableException;
import com.iofairy.except.UnexpectedParameterException;
import com.iofairy.except.UnexpectedTypeException;
import com.iofairy.top.G;
import com.iofairy.top.O;
import com.iofairy.top.S;
import com.iofairy.tuple.Tuple;

import java.util.*;

import static com.iofairy.si.SIBase.*;

/**
 * String Interpolator. <b>It's not thread-safe</b>.<br>
 * 字符串插值器<b>（非线程安全）</b>
 *
 * @since 0.0.1
 */
public class SI {

    private final static int CACHE_SIZE = 1000;
    private final static int NESTED_CACHE_SIZE = 500;
    private final static int KEY_CACHE_SIZE = 2000;
    private final static Map<String, List<StringToken>> TEMPLATE_CACHE = Collections.synchronizedMap(new LRUCache<>(CACHE_SIZE));
    private final static Map<String, List<Object>> NESTED_TEMPLATE_CACHE = Collections.synchronizedMap(new LRUCache<>(NESTED_CACHE_SIZE));

    /**
     * valueMap 中的值需要缓存的临界长度（长度不超过该值的嵌套解析不走缓存）
     */
    private final static int LENGTH_OF_CACHE_THRESHOLD = 30;
    private final static Map<String, String> KEY_CACHE = Collections.synchronizedMap(new LRUCache<>(KEY_CACHE_SIZE));

    /**
     * 全局的变量未定义处理策略。实例未显式设置策略时，沿用此全局策略。
     * 也可作为静态插值 {@link #$(CharSequence, Object...)} 的变量缺失处理策略。
     */
    private volatile static UndefinedVariablePolicy globalUndefinedVariablePolicy = UndefinedVariablePolicy.KEEP;
    /**
     * 全局的变量未定义默认值。变量缺失、且占位符未指定冒号默认值时，
     * 策略为 {@link UndefinedVariablePolicy#DEFAULT} 时使用此值。
     */
    private volatile static String globalUndefinedVariableValue = "";
    /**
     * 全局的过滤器注册表（含内置过滤器）。实例级注册表中的同名过滤器会覆盖全局注册表中的过滤器，
     * 用户也可通过注册同名过滤器覆盖内置过滤器。
     */
    private volatile static Map<String, SIFilter> globalFilters = Collections.synchronizedMap(new LinkedHashMap<>(SIFilters.builtinFilters()));
    /**
     * 全局的未知过滤器异常开关。实例未显式设置时，沿用此全局开关。
     * 默认 {@code true}：过滤器未注册时抛出 {@link UndefinedFilterException}。
     */
    private volatile static boolean globalEnableUndefinedFilterException = true;
    /**
     * 全局的过滤器值转换失败异常开关。实例未显式设置时，沿用此全局开关。
     * 默认 {@code false}：转换型过滤器（{@code dt}/{@code num}/{@code currency}）无法转换值时，
     * 按原样传递（宽容模式）。开启后（严格模式）抛出 {@link IllegalArgumentException}。
     */
    private volatile static boolean globalEnableFilterConvertException = false;

    private final Map<String, Object> valueMap = new HashMap<>();   // 读多写少，未加同步机制

    /**
     * 是否开启嵌套插值
     */
    private boolean enableSIInVariables = false;
    /**
     * 是否在 {@link #valueMap} 的值中开启嵌套插值（{@link #enableSIInVariables} 为 {@code true} 时才有效）
     */
    private boolean enableSIInValues = false;
    /**
     * 是否抛出异常，当 {@link #valueMap} 中不存在指定的变量
     *
     * @deprecated 自 0.7.0 起，请使用 {@link #undefinedVariablePolicy}。字段保留以兼容旧代码：
     * 当 {@link #undefinedVariablePolicy} 未显式设置（为 {@code null}）且本字段为 {@code true} 时，
     * 视为 {@link UndefinedVariablePolicy#EXCEPTION} 策略。
     */
    @Deprecated
    private boolean enableUndefinedVariableException = false;
    /**
     * 变量未定义时的处理策略（{@code null} 表示未显式设置，跟随全局 {@link #globalUndefinedVariablePolicy}）
     */
    private UndefinedVariablePolicy undefinedVariablePolicy = null;
    /**
     * 变量未定义、且占位符未指定冒号默认值时使用的默认值
     * （{@code null} 表示未显式设置，跟随全局 {@link #globalUndefinedVariableValue}）
     */
    private String undefinedVariableValue = null;
    /**
     * 实例级过滤器注册表。查找过滤器时，实例级优先，其次全局注册表 {@link #globalFilters}
     */
    private final Map<String, SIFilter> instanceFilters = new HashMap<>();
    /**
     * 未知过滤器异常开关（{@code null} 表示未显式设置，跟随全局 {@link #globalEnableUndefinedFilterException}）。
     * 默认（全局）为 {@code true}：过滤器未注册时抛出 {@link UndefinedFilterException}；
     * 关闭后（宽容模式）跳过该过滤器，值原样传递
     */
    private Boolean enableUndefinedFilterException = null;
    /**
     * 过滤器值转换失败异常开关（{@code null} 表示未显式设置，跟随全局 {@link #globalEnableFilterConvertException}）。
     * 默认（全局）为 {@code false}：转换型过滤器无法转换值时，按原样传递（宽容模式）
     */
    private Boolean enableFilterConvertException = null;


    private final static String MSG_UNEXPECTED_PARAM = "This parameter is a key, the key must be end with \" ->\" or \" >>>\" or \" >>\". ";

    public SI() {

    }

    public SI(final Tuple... tuples) {
        tuplesPutToMap(tuples);
    }

    public SI(final Map<String, ?> valueMap) {
        if (valueMap != null) this.valueMap.putAll(valueMap);
    }

    public static SI of(final Tuple... tuples) {
        return new SI(tuples);
    }

    public static SI of(final Map<String, ?> map) {
        return new SI(map);
    }

    /**
     * Instantiate an SI object by key-value pairs.
     *
     * @param kvs key-value pairs
     * @return SI object
     * @throws RuntimeException             if the <b>kvs</b> length not be even.
     * @throws NullPointerException         if the <b>key</b> is null.
     * @throws UnexpectedTypeException      if the <b>key</b> is not String.
     * @throws UnexpectedParameterException if the <b>key</b> is not end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;".
     * @since 0.0.1
     */
    public static SI of(Object... kvs) {
        Map<String, Object> kvMap = toMap(false, false, kvs);
        return of(kvMap);
    }

    /**
     * Instantiate an SI object by key-value pairs, and key must be end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;",
     * and key will be removed leading and trailing whitespace. <br>
     * <b>Examples:</b>
     * <blockquote><pre>{@code
     * String infoTemplate = "ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}";
     *
     * SI si = SI.init("         ip ->", "127.0.0.1",
     *                 "         db ->", "testdb",
     *                 "       port ->", 3306,
     *                 "     dbType ->", "mysql",
     *                 " other_info ->", Tuple.of("isCluster", true),
     *                 "description ->", new Object());
     *
     * String dbInfo = si.$(infoTemplate);
     * }</pre></blockquote>
     *
     * @param kvs key-value pairs
     * @return SI object
     * @throws RuntimeException             if the <b>kvs</b> length not be even.
     * @throws NullPointerException         if the <b>key</b> is null.
     * @throws UnexpectedTypeException      if the <b>key</b> is not String.
     * @throws UnexpectedParameterException if the <b>key</b> is not end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;".
     * @since 0.0.1
     */
    public static SI init(Object... kvs) {
        Map<String, Object> kvMap = toMap(true, true, kvs);
        return of(kvMap);
    }

    /**
     * Instantiate an SI object by key-value pairs, and key must be end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;". <br>
     * <b>Examples:</b>
     * <blockquote><pre>{@code
     * SI si = SI.load("ip ->", "127.0.0.1",
     *                 "port ->", 3306,
     *                 "db ->", "testdb",
     *                 "dbType ->", "mysql",
     *                 "other_info ->", Tuple.of("isCluster", true),
     *                 "description ->", new Object());
     *
     *  String dbInfo = si.$("ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}");
     * }</pre></blockquote>
     *
     * @param kvs key-value pairs
     * @return SI object
     * @throws RuntimeException             if the <b>kvs</b> length not be even.
     * @throws NullPointerException         if the <b>key</b> is null.
     * @throws UnexpectedTypeException      if the <b>key</b> is not String.
     * @throws UnexpectedParameterException if the <b>key</b> is not end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;".
     * @since 0.0.1
     */
    public static SI load(Object... kvs) {
        Map<String, Object> kvMap = toMap(true, false, kvs);
        return of(kvMap);
    }

    public SI add(Tuple... tuples) {
        tuplesPutToMap(tuples);
        return this;
    }

    public SI add(Map<String, ?> valueMap) {
        if (valueMap != null) this.valueMap.putAll(valueMap);
        return this;
    }

    /**
     * Add key-value pairs to this SI object.
     *
     * @param kvs key-value pairs
     * @return this SI object
     * @throws RuntimeException        if the <b>kvs</b> length not be even.
     * @throws NullPointerException    if the <b>key</b> is null.
     * @throws UnexpectedTypeException if the <b>key</b> is not String.
     * @since 0.0.1
     */
    public SI add(Object... kvs) {
        Map<String, Object> kvMap = toMap(false, false, kvs);
        return this.add(kvMap);
    }

    /**
     * Fill key-value pairs to this SI object. And key must be end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;",
     * and key will be removed leading and trailing whitespace. <br>
     * <b>Examples:</b>
     * <blockquote><pre>{@code
     * String infoTemplate = "ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}";
     * SI si = SI.of();
     * si.fill("         ip ->", "127.0.0.1",
     *         "         db ->", "testdb",
     *         "       port ->", 3306,
     *         "     dbType ->", "mysql",
     *         " other_info ->", Tuple.of("isCluster", true),
     *         "description ->", new Object());
     *
     * String dbInfo = si.$(infoTemplate);
     * }</pre></blockquote>
     *
     * @param kvs key-value pairs
     * @return this SI object
     * @throws RuntimeException             if the <b>kvs</b> length not be even.
     * @throws NullPointerException         if the <b>key</b> is null.
     * @throws UnexpectedTypeException      if the <b>key</b> is not String.
     * @throws UnexpectedParameterException if the <b>key</b> is not end with " -&gt;" or " &gt;&gt;&gt;" or " &gt;&gt;".
     * @since 0.0.1
     */
    public SI fill(Object... kvs) {
        Map<String, Object> kvMap = toMap(true, true, kvs);
        return this.add(kvMap);
    }

    public SI set(Tuple... tuples) {
        valueMap.clear();
        return this.add(tuples);
    }

    public SI set(Map<String, ?> valueMap) {
        this.valueMap.clear();
        return this.add(valueMap);
    }

    /**
     * Reset this SI object with key-value pairs.
     *
     * @param kvs key-value pairs
     * @return this SI object
     * @throws RuntimeException        if the <b>kvs</b> length not be even.
     * @throws NullPointerException    if the <b>key</b> is null.
     * @throws UnexpectedTypeException if the <b>key</b> is not String.
     * @since 0.0.1
     */
    public SI set(Object... kvs) {
        valueMap.clear();
        Map<String, Object> kvMap = toMap(false, false, kvs);
        return this.add(kvMap);
    }

    public SI del(String... keys) {
        if (keys != null) {
            Arrays.stream(keys).forEach(valueMap::remove);
        }
        return this;
    }

    private void tuplesPutToMap(Tuple... tuples) {
        if (tuples != null) {
            Arrays.stream(tuples)
                    .filter(e -> e != null && e.arity() != 0)
                    .forEach(t -> valueMap.putAll(t.toMap()));
        }
    }

    /**
     * Interpolating for strings.<br>
     * 执行插值程序，解析字符串
     *
     * @param source source string
     * @return string that has been processed
     * @throws CircularReferencesException when the circular reference occurs
     * @throws UndefinedVariableException  No variable was found during string interpolation and the effective {@link UndefinedVariablePolicy} is {@link UndefinedVariablePolicy#EXCEPTION}.
     *                                     变量缺失（且占位符未指定冒号默认值）、且生效策略为 {@link UndefinedVariablePolicy#EXCEPTION} 时抛出。
     * @since 0.0.1
     */
    public String $(CharSequence source) {
        if (source == null) return null;
        if (S.isBlank(source)) return source.toString();

        String sourceString = source.toString();

        StringBuilder interpolated = new StringBuilder();

        /*
         嵌套模式智能降级：仅当模板存在真正的嵌套占位符（未闭合的 ${...} 内部又出现 ${）时才走嵌套解析器；
         否则走简单解析器，保证全局开启嵌套模式后，管道语法、`:~ ` 日期 pattern 与过滤器依然生效。
         */
        if (enableSIInVariables && StringExtractor.containsNestedPlaceholder(sourceString)) {
            List<Object> nestedTokens = getNestedTokens(sourceString);

            for (Object token : nestedTokens) {
                if (token instanceof NestedStringToken) {
                    List<String> variablesStack = new ArrayList<>();
                    Object afterInterpolated = interpolate(sourceString, (NestedStringToken) token, variablesStack);
                    interpolated.append(afterInterpolated);
                } else {
                    interpolated.append(token);
                }
            }
        } else {
            interpolated.append(traverseSimpleInterpolation(sourceString, getTokens(sourceString), new ArrayList<>()));
        }

        return interpolated.toString();
    }

    /**
     * Traverses the simple (non-nested) tokens and interpolates them with the pipeline
     * filters, the `:~ ` date pattern and the undefined-variable policy. <br>
     * 遍历简单（非嵌套）token 进行插值，管道过滤器、`:~ ` 日期 pattern 与缺失值策略均生效。
     *
     * @param source         原始字符串
     * @param tokens         简单解析器产出的 tokens
     * @param variablesStack 变量栈（用于循环引用检查）
     * @return 插值后的字符串
     * @since 0.7.0
     */
    private String traverseSimpleInterpolation(String source, List<StringToken> tokens, List<String> variablesStack) {
        StringBuilder sb = new StringBuilder();
        UndefinedVariablePolicy policy = effectiveUndefinedVariablePolicy();
        String undefinedValue = effectiveUndefinedVariableValue();

        for (StringToken token : tokens) {
            String value = token.value;
            if (token.type == StringType.STRING) {
                sb.append(value);
            } else if (valueMap.containsKey(value)) {
                Object o = valueMap.get(value);
                if (enableSIInValues && o != null && o.toString().contains(PREFIX)) {
                    /*
                     变量的值中包含 `${...}`：递归解析值（值的二次插值，与嵌套模式语义一致）
                     */
                    o = resolveValueSI(source, value, o.toString(), variablesStack);
                }
                if (S.isNotBlank(token.pattern) && o != null) {
                    /*
                     `:~ ` 日期 pattern 等价于链首的 `dt(pattern)` 过滤器，
                     转换失败按开关决定抛异常（严格）或原样传递（宽容）
                     */
                    o = dtConvert(o, token.pattern, isEnableFilterConvertException());
                }
                o = applyFilters(o, token.filters, source);
                sb.append(o);
            } else if (token.defaultValue != null) {
                /*
                 占位符指定了冒号默认值（`${name: defaultValue}`），
                 无论何种策略，均优先使用冒号默认值，不抛出异常。
                 冒号默认值同样经过 dt 转换与过滤器链
                 */
                Object o = token.defaultValue;
                if (S.isNotBlank(token.pattern)) {
                    o = dtConvert(o, token.pattern, isEnableFilterConvertException());
                }
                o = applyFilters(o, token.filters, source);
                sb.append(o);
            } else {
                /*
                 变量缺失，且占位符未指定冒号默认值，按策略处理
                 */
                switch (policy) {
                    case KEEP:
                        sb.append(token.originValue);
                        break;
                    case DEFAULT:
                        sb.append(undefinedValue);
                        break;
                    case EXCEPTION:
                        throw new UndefinedVariableException("Cannot resolve variable `${value}` in \"${sourceString}\". ", value, source);
                }
            }
        }
        return sb.toString();
    }

    /**
     * 字符串插值处理
     *
     * @param source         原始字符串
     * @param nestedToken    nestedToken
     * @param variablesStack 变量栈
     * @return 插值后的字符串
     * @since 0.4.0
     */
    private Object interpolate(String source, NestedStringToken nestedToken, List<String> variablesStack) {
        String key = traverseInterpolation(source, variablesStack, nestedToken.key);

        if (valueMap.containsKey(key)) {
            Object obj = valueMap.get(key);
            if (!enableSIInValues || obj == null) return obj;

            if (!obj.toString().contains(PREFIX)) {         // valueMap的值中不包含 ${
                return obj;
            }
            return resolveValueSI(source, key, obj.toString(), variablesStack);
        } else {
            /*
             占位符指定了冒号默认值时，无论何种策略，均优先使用冒号默认值，不抛出异常
             */
            if (!nestedToken.defaultValue.isEmpty()) {
                return traverseInterpolation(source, variablesStack, nestedToken.defaultValue);
            }

            /*
             变量缺失，且占位符未指定冒号默认值，按策略处理
             */
            switch (effectiveUndefinedVariablePolicy()) {
                case KEEP:
                    return PREFIX + key + SUFFIX;
                case DEFAULT:
                    return effectiveUndefinedVariableValue();
                case EXCEPTION:
                default:
                    throw new UndefinedVariableException("Cannot resolve variable `${key}` in \"${source}\". ", key, source);
            }
        }
    }

    /**
     * 遍历token进行字符串插值
     *
     * @param source         原始字符串
     * @param variablesStack 变量栈
     * @param tokens         tokens
     * @return 插值后的字符串
     * @since 0.4.0
     */
    private String traverseInterpolation(String source, List<String> variablesStack, List<Object> tokens) {
        StringBuilder sb = new StringBuilder();
        for (Object token : tokens) {
            if (token instanceof NestedStringToken) {
                sb.append(interpolate(source, (NestedStringToken) token, variablesStack));
            } else {
                sb.append(token);
            }
        }
        return sb.toString();
    }


    /**
     * Check for circular references when inspecting string interpolation. <br>
     * 检查字符串插值时是否有存在循环引用
     *
     * @param variable       当前检查的变量
     * @param variablesStack 变量栈
     * @param source         原始字符串
     * @since 0.4.0
     */
    private void checkCyclic(final String variable, final List<String> variablesStack, final String source) {
        if (!variablesStack.contains(variable)) {
            return;
        }
        variablesStack.add(variable);
        throw new CircularReferencesException("Circular references in string interpolation of ${source}: ${variablesStack}", G.toString(source), String.join(" -> ", variablesStack));
    }

    /**
     * Resolves the second-level interpolation when the variable's value itself contains
     * <code>${...}</code> placeholders (shared by the nested path and the simple path). <br>
     * 变量的值本身包含 <code>${...}</code> 占位符时，对值进行二次插值解析
     * （嵌套路径与简单路径共用，语义一致）。
     *
     * @param source         原始字符串
     * @param key            当前解析的变量名
     * @param value          变量的值（包含 <code>${...}</code>）
     * @param variablesStack 变量栈
     * @return 插值后的值
     * @throws CircularReferencesException when the circular reference occurs
     * @since 0.7.0
     */
    private Object resolveValueSI(String source, String key, String value, List<String> variablesStack) {
        checkCyclic(key, variablesStack, source);
        variablesStack.add(key);

        String resolved;
        /*
         值的解析同样智能降级：值中存在真正的嵌套占位符，或存在简单解析器无法识别的
         换行占位符（此类占位符只有嵌套解析器能识别，保持嵌套解析以兼容旧语义）时，
         走嵌套解析器；否则走简单解析器，保证值中的管道语法、`:~ ` 日期 pattern 与过滤器依然生效。
         */
        if (StringExtractor.containsNestedPlaceholder(value) || StringExtractor.containsMultilinePlaceholder(value)) {
            List<Object> tokens = value.length() <= LENGTH_OF_CACHE_THRESHOLD ? StringExtractor.nestedParse(value) : getNestedTokens(value);
            resolved = traverseInterpolation(source, variablesStack, tokens);
        } else {
            resolved = traverseSimpleInterpolation(source, getTokens(value), variablesStack);
        }

        variablesStack.remove(variablesStack.size() - 1);
        return resolved;
    }

    private static List<Object> getNestedTokens(String source) {
        List<Object> tokens;
        if (NESTED_TEMPLATE_CACHE.containsKey(source)) {
            tokens = NESTED_TEMPLATE_CACHE.get(source);
        } else {
            tokens = StringExtractor.nestedParse(source);
            NESTED_TEMPLATE_CACHE.put(source, tokens);
        }
        return tokens;
    }

    /**
     * Interpolating for strings.<br>
     * 字符串插值
     *
     * @param source    source string
     * @param arguments arguments
     * @return string that has been processed
     * @since 0.3.3
     */
    public static String $(CharSequence source, Object... arguments) {
        if (source == null) return null;
        if (S.isBlank(source)) return source.toString();
        int length = G.isEmpty(arguments) ? 0 : arguments.length;

        int placeholderCount = 0;
        List<StringToken> tokens = getTokens(source.toString());
        StringBuilder parsed = new StringBuilder();
        for (StringToken token : tokens) {
            String value = token.value;
            if (token.type == StringType.STRING) {
                parsed.append(value);
            } else {
                if (placeholderCount < length) {
                    Object argument = arguments[placeholderCount];
                    if (argument != null && S.isNotBlank(token.pattern)) {
                        /*
                         `:~ ` 日期 pattern 等价于链首的 `dt(pattern)` 过滤器，
                         转换失败按开关决定抛异常（严格）或原样传递（宽容）
                         */
                        argument = dtConvert(argument, token.pattern, globalEnableFilterConvertException);
                    }
                    argument = applyGlobalFilters(argument, token.filters, source.toString());
                    parsed.append(argument);
                    placeholderCount++;
                } else {
                    /*
                     占位符数量多于参数数量，视为变量缺失
                     */
                    if (token.defaultValue != null) {
                        /*
                         占位符指定了冒号默认值时，无论何种策略，均优先使用冒号默认值，不抛出异常。
                         冒号默认值同样经过 dt 转换与过滤器链
                         */
                        Object dv = token.defaultValue;
                        if (S.isNotBlank(token.pattern)) {
                            dv = dtConvert(dv, token.pattern, globalEnableFilterConvertException);
                        }
                        dv = applyGlobalFilters(dv, token.filters, source.toString());
                        parsed.append(dv);
                    } else {
                        switch (globalUndefinedVariablePolicy) {
                            case KEEP:
                                parsed.append(token.originValue);
                                break;
                            case DEFAULT:
                                parsed.append(globalUndefinedVariableValue);
                                break;
                            case EXCEPTION:
                                throw new UndefinedVariableException("Cannot resolve variable `${value}` in \"${sourceString}\". ", token.value, source.toString());
                        }
                    }
                }
            }
        }

        return parsed.toString();
    }

    private static List<StringToken> getTokens(String source) {
        List<StringToken> tokens;
        if (TEMPLATE_CACHE.containsKey(source)) {
            tokens = TEMPLATE_CACHE.get(source);
        } else {
            tokens = StringExtractor.split(source);
            TEMPLATE_CACHE.put(source, tokens);
        }
        return tokens;
    }

    /**
     * Get the variable names (placeholder names) from the source string, in order of appearance.
     * <p>
     * Only the name inside <code>${...}</code> is returned. The default value (after <code>": "</code>)
     * and the date pattern (after <code>":~ "</code>) are excluded. The escaped placeholder
     * <code>${}</code> is ignored. Nested placeholders are not supported. Variable names are not
     * trimmed, which keeps the same parsing rule as <code>$()</code>.
     * </p>
     * <br>
     * 获取字符串中的变量名（占位符名称）列表，按出现顺序返回，不去重。
     * <p>
     * 仅返回 <code>${...}</code> 中的变量名，不包含默认值（<code>": "</code> 之后的部分）
     * 与日期格式化 pattern（<code>":~ "</code> 之后的部分）。转义占位符 <code>${}</code> 会被忽略，
     * 不支持嵌套占位符。变量名不做 trim 处理，与 <code>$()</code> 的解析规则保持一致。
     * </p>
     *
     * @param source source string. 待解析的字符串
     * @return variable names, or an empty list if <code>source</code> is null or blank.
     * 变量名列表，若 <code>source</code> 为 null 或空白字符串则返回空列表
     * @since 0.7.0
     */
    public static List<String> getVariableNames(CharSequence source) {
        List<String> variableNames = new ArrayList<>();
        if (source == null || S.isBlank(source)) return variableNames;

        for (StringToken token : getTokens(source.toString())) {
            if (token.type == StringType.VARIABLE) {
                variableNames.add(token.value);
            }
        }
        return variableNames;
    }

    /**
     * Get the distinct variable names from the source string.
     * <p>
     * The order is kept by the first occurrence of each name (same as {@code Stream.distinct()}).
     * Parsing rules are identical to {@link #getVariableNames(CharSequence)}.
     * </p>
     * 获取字符串中去重后的变量名列表。<br>
     * <p>
     * 按变量名首次出现的顺序保留（与 {@code Stream.distinct()} 一致），解析规则与
     * {@link #getVariableNames(CharSequence)} 完全相同。
     * </p>
     *
     * @param source source string. 待解析的字符串
     * @return distinct variable names, or an empty list if <code>source</code> is null or blank.
     * 去重后的变量名列表，若 <code>source</code> 为 null 或空白字符串则返回空列表
     * @since 0.7.0
     */
    public static Set<String> getVariableNameSet(CharSequence source) {
        return new LinkedHashSet<>(getVariableNames(source));
    }

    public Map<String, Object> getValueMap() {
        return Collections.unmodifiableMap(valueMap);
    }

    private static Map<String, Object> toMap(boolean withSuffix, boolean needTrim, Object... kvs) {
        Map<String, Object> kvMap = new HashMap<>();
        if (kvs == null || kvs.length == 0) return kvMap;
        O.verifyMapKV(false, true, false, kvs);

        for (int i = 0; i < kvs.length; i++) {
            if (i % 2 == 0) {
                String k = (String) kvs[i];
                if (withSuffix) {
                    String cacheKey = (needTrim ? "init -> " : "load -> ") + k;

                    if (KEY_CACHE.containsKey(cacheKey)) {
                        kvMap.put(KEY_CACHE.get(cacheKey), kvs[i + 1]);
                    } else {
                        String tempKey = k;
                        if (needTrim) tempKey = k.replaceAll("[\\s　]+$", "");  // 删除尾部的空白字符，包括中文空格
                        boolean isEndThreeGT = tempKey.endsWith(" >>>");
                        if (tempKey.endsWith(" ->") || isEndThreeGT || tempKey.endsWith(" >>")) {
                            // 删除后缀符
                            String realKey = tempKey.substring(0, tempKey.length() - (isEndThreeGT ? 4 : 3));
                            realKey = needTrim ? realKey.trim() : realKey;

                            KEY_CACHE.put(cacheKey, realKey);
                            kvMap.put(realKey, kvs[i + 1]);
                        } else {
                            throw new UnexpectedParameterException("Index: ${i}. ${paramsMsg}", i, MSG_UNEXPECTED_PARAM);
                        }
                    }
                } else {
                    kvMap.put(k, kvs[i + 1]);
                }

            }
        }
        return kvMap;
    }

    @Override
    public String toString() {
        return getClass().getName() + "@" + Integer.toHexString(hashCode());
    }

    /**
     * Simple LRU Cache, <b>this implementation is not synchronized and not thread-safe.</b>
     *
     * @param <K> key type
     * @param <V> value type
     */
    static class LRUCache<K, V> extends LinkedHashMap<K, V> {
        private final int maxEntries;

        public LRUCache(final int maxEntries) {
            super(maxEntries + 1, 1.0f, true);
            this.maxEntries = maxEntries;
        }

        public LRUCache(final int maxEntries, float loadFactor) {
            super(maxEntries + 1, loadFactor, true);
            this.maxEntries = maxEntries;
        }

        @Override
        protected boolean removeEldestEntry(final Map.Entry<K, V> eldest) {
            return size() > maxEntries;
        }
    }

    /*###################################################################################
     ************************************************************************************
     ------------------------------------------------------------------------------------
     *********************             JavaBean 属性方法             *********************
     ------------------------------------------------------------------------------------
     ************************************************************************************
     ###################################################################################*/

    /**
     * 获取最终生效的变量未定义处理策略。<br>
     * 优先级：实例显式设置 {@link #setUndefinedVariablePolicy(UndefinedVariablePolicy)} &gt;
     * {@link #setEnableUndefinedVariableException(boolean)}（为 {@code true} 时映射为 {@link UndefinedVariablePolicy#EXCEPTION}）&gt;
     * 全局 {@link #setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy)} &gt; {@link UndefinedVariablePolicy#KEEP}。
     *
     * @return 最终生效的策略
     * @since 0.7.0
     */
    public UndefinedVariablePolicy getUndefinedVariablePolicy() {
        return effectiveUndefinedVariablePolicy();
    }

    /**
     * 设置变量未定义时的处理策略。传 {@code null} 表示清除显式设置，恢复跟随全局策略
     * {@link #setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy)}。
     *
     * @param undefinedVariablePolicy 变量未定义时的处理策略，{@code null} 表示跟随全局
     * @return this SI object
     * @see UndefinedVariablePolicy
     * @since 0.7.0
     */
    public SI setUndefinedVariablePolicy(UndefinedVariablePolicy undefinedVariablePolicy) {
        this.undefinedVariablePolicy = undefinedVariablePolicy;
        return this;
    }

    /**
     * 获取最终生效的变量未定义默认值（策略为 {@link UndefinedVariablePolicy#DEFAULT} 且变量缺失、
     * 占位符未指定冒号默认值时使用）。实例未显式设置时，返回全局值
     * {@link #getGlobalUndefinedVariableValue()}。
     *
     * @return 最终生效的变量未定义默认值
     * @since 0.7.0
     */
    public String getUndefinedVariableValue() {
        return effectiveUndefinedVariableValue();
    }

    /**
     * 设置变量未定义时的默认值（策略为 {@link UndefinedVariablePolicy#DEFAULT} 且变量缺失、
     * 占位符未指定冒号默认值时使用）。传 {@code null} 表示清除显式设置，恢复跟随全局值
     * {@link #setGlobalUndefinedVariableValue(String)}。
     * <p>
     * 该默认值<b>不做</b>日期 pattern 格式化，原样输出；如需渲染 <code>null</code> 文本，请传入字符串 {@code "null"}。
     * </p>
     *
     * @param undefinedVariableValue 变量未定义时使用的默认值，{@code null} 表示跟随全局
     * @return this SI object
     * @since 0.7.0
     */
    public SI setUndefinedVariableValue(String undefinedVariableValue) {
        this.undefinedVariableValue = undefinedVariableValue;
        return this;
    }

    /**
     * 获取全局的变量未定义处理策略。
     *
     * @return 全局策略，默认为 {@link UndefinedVariablePolicy#KEEP}
     * @since 0.7.0
     */
    public static UndefinedVariablePolicy getGlobalUndefinedVariablePolicy() {
        return globalUndefinedVariablePolicy;
    }

    /**
     * 设置全局的变量未定义处理策略。实例未显式设置策略时，自动沿用此全局策略；
     * 静态插值 {@link #$(CharSequence, Object...)} 的变量缺失行为也由此策略决定。传 {@code null} 表示重置为 {@link UndefinedVariablePolicy#KEEP}。
     *
     * @param undefinedVariablePolicy 全局策略，{@code null} 表示重置为 {@link UndefinedVariablePolicy#KEEP}
     * @see UndefinedVariablePolicy
     * @since 0.7.0
     */
    public static void setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy undefinedVariablePolicy) {
        globalUndefinedVariablePolicy = undefinedVariablePolicy == null ? UndefinedVariablePolicy.KEEP : undefinedVariablePolicy;
    }

    /**
     * 获取全局的变量未定义默认值。
     *
     * @return 全局的变量未定义默认值，默认为空字符串 <code>""</code>
     * @since 0.7.0
     */
    public static String getGlobalUndefinedVariableValue() {
        return globalUndefinedVariableValue;
    }

    /**
     * 设置全局的变量未定义默认值。实例未显式设置默认值时，自动沿用此全局值。
     * 传 {@code null} 表示重置为空字符串 <code>""</code>。
     *
     * @param undefinedVariableValue 全局的变量未定义默认值，{@code null} 表示重置为 <code>""</code>
     * @since 0.7.0
     */
    public static void setGlobalUndefinedVariableValue(String undefinedVariableValue) {
        globalUndefinedVariableValue = undefinedVariableValue == null ? "" : undefinedVariableValue;
    }

    /**
     * 解析最终生效的变量未定义处理策略。
     *
     * @return 最终生效的 {@link UndefinedVariablePolicy}（实例级显式设置优先，
     * 其次兼容老开关 {@code enableUndefinedVariableException}，否则为全局策略）
     */
    private UndefinedVariablePolicy effectiveUndefinedVariablePolicy() {
        if (undefinedVariablePolicy != null) return undefinedVariablePolicy;
        if (enableUndefinedVariableException) return UndefinedVariablePolicy.EXCEPTION;
        return globalUndefinedVariablePolicy;
    }

    /**
     * 解析最终生效的变量未定义默认值。
     *
     * @return 最终生效的变量未定义默认值（实例级显式设置优先，否则为全局值；未配置时为空字符串 <code>""</code>）
     */
    private String effectiveUndefinedVariableValue() {
        return undefinedVariableValue != null ? undefinedVariableValue : globalUndefinedVariableValue;
    }

    /*####################################################
     -----------       过滤器注册与开关 API      -----------
     ####################################################*/

    /**
     * Registers an instance-level filter. The instance-level filter overrides the global filter
     * (including built-in filters) with the same name. <br>
     * 注册实例级过滤器。实例级过滤器会覆盖全局过滤器表（含内置过滤器）中的同名过滤器。
     *
     * @param name   filter name, e.g. {@code "mask"}. 过滤器名，如 {@code "mask"}
     * @param filter filter function. 过滤器函数
     * @return this SI object
     * @throws UnexpectedParameterException when the <code>name</code> is empty or the <code>filter</code> is <code>null</code>
     * @see SIFilter
     * @since 0.7.0
     */
    public SI registerFilter(String name, SIFilter filter) {
        if (S.isBlank(name) || filter == null) {
            throw new UnexpectedParameterException("The `name` and `filter` of the filter to be registered must not be null or empty! ");
        }

        instanceFilters.put(name, filter);
        return this;
    }

    /**
     * Unregisters the instance-level filter. After unregistration, the filter with the same name in
     * the global filter table (if any) takes effect again. <br>
     * 注销实例级过滤器。注销后，全局过滤器表（若有）中的同名过滤器重新生效。
     *
     * @param name filter name. 过滤器名
     * @return this SI object
     * @since 0.7.0
     */
    public SI unregisterFilter(String name) {
        if (name != null) instanceFilters.remove(name);
        return this;
    }

    /**
     * Registers a global filter. The global filter can be overridden by an instance-level filter with
     * the same name, or by re-registering with the same name (including built-in filters). <br>
     * 注册全局过滤器。全局过滤器会被实例级同名过滤器覆盖，也可通过注册同名过滤器再次覆盖（含内置过滤器）。
     *
     * @param name   filter name, e.g. {@code "fx"}. 过滤器名，如 {@code "fx"}
     * @param filter filter function. 过滤器函数
     * @throws UnexpectedParameterException when the <code>name</code> is empty or the <code>filter</code> is <code>null</code>
     * @see SIFilter
     * @since 0.7.0
     */
    public static void registerGlobalFilter(String name, SIFilter filter) {
        if (S.isBlank(name) || filter == null) {
            throw new UnexpectedParameterException("The `name` and `filter` of the filter to be registered must not be null or empty! ");
        }
        globalFilters.put(name, filter);
    }

    /**
     * Unregisters the global filter. Note: built-in filters can also be unregistered this way. <br>
     * 注销全局过滤器。注意：内置过滤器也可通过此方式注销。
     *
     * @param name filter name. 过滤器名
     * @since 0.7.0
     */
    public static void unregisterGlobalFilter(String name) {
        if (name != null) globalFilters.remove(name);
    }

    /**
     * Sets the instance-level switch for the undefined filter exception ({@code null} means following
     * the global switch). When enabled (the default), an {@link UndefinedFilterException} is thrown when
     * a filter is not registered; when disabled (lenient mode), the unknown filter is skipped and the
     * value is passed as-is. <br>
     * 设置实例级的未知过滤器异常开关（{@code null} 表示跟随全局开关）。
     * 开启时（默认），过滤器未注册则抛出 {@link UndefinedFilterException}；
     * 关闭后（宽容模式），跳过该过滤器，值原样传递。
     *
     * @param enableUndefinedFilterException {@code true}: throw exception (strict); {@code false}: skip unknown filter (lenient);
     *                                       {@code null}: follow the global switch
     * @return this SI object
     * @since 0.7.0
     */
    public SI setEnableUndefinedFilterException(Boolean enableUndefinedFilterException) {
        this.enableUndefinedFilterException = enableUndefinedFilterException;
        return this;
    }

    /**
     * Gets the effective switch for the undefined filter exception (the instance-level switch if
     * explicitly set, otherwise the global switch). <br>
     * 获取最终生效的未知过滤器异常开关（实例级显式设置优先，否则为全局开关）。
     *
     * @return the effective switch, default {@code true}
     * @since 0.7.0
     */
    public boolean isEnableUndefinedFilterException() {
        return enableUndefinedFilterException == null ? globalEnableUndefinedFilterException : enableUndefinedFilterException;
    }

    /**
     * Sets the instance-level switch for the filter value conversion exception ({@code null} means
     * following the global switch). When disabled (the default, lenient mode), the original value is
     * passed as-is when a conversion filter ({@code dt}/{@code num}/{@code currency}) fails to convert
     * the value; when enabled (strict mode), an {@link IllegalArgumentException} is thrown. <br>
     * 设置实例级的过滤器值转换失败异常开关（{@code null} 表示跟随全局开关）。
     * 关闭时（默认，宽容模式），转换型过滤器（{@code dt}/{@code num}/{@code currency}）无法转换值时按原样传递；
     * 开启后（严格模式）抛出 {@link IllegalArgumentException}。
     *
     * @param enableFilterConvertException {@code true}: throw exception (strict); {@code false}: pass the original value as-is (lenient);
     *                                     {@code null}: follow the global switch
     * @return this SI object
     * @since 0.7.0
     */
    public SI setEnableFilterConvertException(Boolean enableFilterConvertException) {
        this.enableFilterConvertException = enableFilterConvertException;
        return this;
    }

    /**
     * Gets the effective switch for the filter value conversion exception (the instance-level switch
     * if explicitly set, otherwise the global switch). <br>
     * 获取最终生效的过滤器值转换失败异常开关（实例级显式设置优先，否则为全局开关）。
     *
     * @return the effective switch, default {@code false}
     * @since 0.7.0
     */
    public boolean isEnableFilterConvertException() {
        return enableFilterConvertException == null ? globalEnableFilterConvertException : enableFilterConvertException;
    }

    /**
     * Sets the global switch for the undefined filter exception. The instance without an explicit
     * switch follows this global switch. <br>
     * 设置全局的未知过滤器异常开关。实例未显式设置开关时，沿用此全局开关。
     *
     * @param enableUndefinedFilterException {@code true}: throw exception (strict, the default); {@code false}: skip unknown filter (lenient)
     * @since 0.7.0
     */
    public static void setGlobalEnableUndefinedFilterException(boolean enableUndefinedFilterException) {
        globalEnableUndefinedFilterException = enableUndefinedFilterException;
    }

    /**
     * Gets the global switch for the undefined filter exception.
     *
     * @return the global switch, default {@code true}
     * @since 0.7.0
     */
    public static boolean isGlobalEnableUndefinedFilterException() {
        return globalEnableUndefinedFilterException;
    }

    /**
     * Sets the global switch for the filter value conversion exception. The instance without an
     * explicit switch follows this global switch. <br>
     * 设置全局的过滤器值转换失败异常开关。实例未显式设置开关时，沿用此全局开关。
     *
     * @param enableFilterConvertException {@code true}: throw exception (strict); {@code false}: pass the original value as-is (lenient, the default)
     * @since 0.7.0
     */
    public static void setGlobalEnableFilterConvertException(boolean enableFilterConvertException) {
        globalEnableFilterConvertException = enableFilterConvertException;
    }

    /**
     * Gets the global switch for the filter value conversion exception.
     *
     * @return the global switch, default {@code false}
     * @since 0.7.0
     */
    public static boolean isGlobalEnableFilterConvertException() {
        return globalEnableFilterConvertException;
    }

    /*####################################################
     -------   过滤器链执行 Filter chain execution   -------
     ####################################################*/

    /**
     * Applies the filter chain (instance-level filters first, then global filters).
     * {@code null} values skip the whole chain. Unknown filters: throw exception or skip according to
     * the switch. Conversion failures ({@link FilterConvertException}): re-throw or interrupt the chain
     * and pass the original value as-is, according to the switch. <br>
     * 应用过滤器链（实例级过滤器优先，其次全局过滤器）。
     * {@code null} 值跳过整条链；未知过滤器按开关决定抛异常或跳过；
     * 转换失败（{@link FilterConvertException}）按开关决定重新抛出，或中断链并按原样传递原始值。
     *
     * @param value        the value to be filtered, may be {@code null}
     * @param filters      the filter chain, may be empty
     * @param sourceString the original source string (for error messages)
     * @return the filtered value
     */
    private Object applyFilters(Object value, List<FilterSpec> filters, String sourceString) {
        if (value == null || filters == null || filters.isEmpty()) return value;
        boolean strictConvert = enableFilterConvertException == null ? globalEnableFilterConvertException : enableFilterConvertException;
        boolean strictFilter = enableUndefinedFilterException == null ? globalEnableUndefinedFilterException : enableUndefinedFilterException;

        for (FilterSpec spec : filters) {
            SIFilter filter = instanceFilters.get(spec.name);
            if (filter == null) filter = globalFilters.get(spec.name);
            if (filter == null) {
                if (strictFilter) {
                    throw new UndefinedFilterException("Cannot resolve filter `" + spec.name + "` in \"" + sourceString + "\". ");
                }
                continue;
            }
            try {
                value = filter.apply(value, spec.args);
            } catch (FilterConvertException e) {
                if (strictConvert) throw new IllegalArgumentException(e.getMessage(), e);
                return value;   // 宽容模式：中断过滤器链，按原样传递
            }
        }
        return value;
    }

    /**
     * Applies the global filter chain (for the static interpolation {@link #$(CharSequence, Object...)}).
     * {@code null} values skip the whole chain. Unknown filters: throw exception or skip according to
     * the global switch. Conversion failures ({@link FilterConvertException}): re-throw or interrupt the
     * chain and pass the original value as-is, according to the global switch. <br>
     * 应用全局过滤器链（用于静态插值 {@link #$(CharSequence, Object...)}）。
     * {@code null} 值跳过整条链；未知过滤器按全局开关决定抛异常或跳过；
     * 转换失败（{@link FilterConvertException}）按全局开关决定重新抛出，或中断链并按原样传递原始值。
     *
     * @param value        the value to be filtered, may be {@code null}
     * @param filters      the filter chain, may be empty
     * @param sourceString the original source string (for error messages)
     * @return the filtered value
     * @see #applyFilters(Object, List, String)
     */
    private static Object applyGlobalFilters(Object value, List<FilterSpec> filters, String sourceString) {
        if (value == null || filters == null || filters.isEmpty()) return value;
        for (FilterSpec spec : filters) {
            SIFilter filter = globalFilters.get(spec.name);
            if (filter == null) {
                if (globalEnableUndefinedFilterException) {
                    throw new UndefinedFilterException("Cannot resolve filter `" + spec.name + "` in \"" + sourceString + "\". ");
                }
                continue;
            }
            try {
                value = filter.apply(value, spec.args);
            } catch (FilterConvertException e) {
                if (globalEnableFilterConvertException) throw new IllegalArgumentException(e.getMessage(), e);
                return value;   // 宽容模式：中断过滤器链，按原样传递
            }
        }
        return value;
    }

    /**
     * Formats the value with the date pattern (equivalent to a leading {@code dt(pattern)} filter).
     * Conversion failure: throw exception (strict) or pass the original value as-is (lenient). <br>
     * 按日期 pattern 格式化值（等价于链首的 {@code dt(pattern)} 过滤器）。
     * 转换失败：严格模式抛异常，宽容模式按原样传递。
     *
     * @param value         the value to be formatted
     * @param pattern       the date pattern
     * @param strictConvert whether to throw an exception on conversion failure
     * @return the formatted value, or the original value in lenient mode on failure
     */
    private static Object dtConvert(Object value, String pattern, boolean strictConvert) {
        if (value == null) return null;
        try {
            return SIFilters.formatDT(value, pattern);
        } catch (FilterConvertException e) {
            if (strictConvert) throw new IllegalArgumentException(e.getMessage(), e);
            return value;
        }
    }

    public boolean isEnableSIInVariables() {
        return enableSIInVariables;
    }

    public SI setEnableSIInVariables(boolean enableSIInVariables) {
        this.enableSIInVariables = enableSIInVariables;
        return this;
    }

    public boolean isEnableSIInValues() {
        return enableSIInValues;
    }

    public SI setEnableSIInValues(boolean enableSIInValues) {
        this.enableSIInValues = enableSIInValues;
        return this;
    }

    public SI setEnableNestedSI(boolean enableNestedSI) {
        this.enableSIInVariables = enableNestedSI;
        this.enableSIInValues = enableNestedSI;
        return this;
    }

    /**
     * 获取是否在 {@link #valueMap} 中不存在指定的变量时抛出异常
     *
     * @return 是否抛出异常
     * @deprecated 自 0.7.0 起请使用 {@link #getUndefinedVariablePolicy()}。
     */
    @Deprecated
    public boolean isEnableUndefinedVariableException() {
        return enableUndefinedVariableException;
    }

    /**
     * 设置是否抛出异常，当 {@link #valueMap} 中不存在指定的变量
     *
     * @param enableUndefinedVariableException 是否抛出异常
     * @return this SI object
     * @deprecated 自 0.7.0 起请使用 {@link #setUndefinedVariablePolicy(UndefinedVariablePolicy)}：
     * 传 {@code true} 等效于 {@link UndefinedVariablePolicy#EXCEPTION}（实例策略未显式设置时）。
     * 注意：占位符指定了冒号默认值（如 <code>${name: N/A}</code>）时，变量缺失将<b>优先使用冒号默认值</b>，不再抛出异常。
     */
    @Deprecated
    public SI setEnableUndefinedVariableException(boolean enableUndefinedVariableException) {
        this.enableUndefinedVariableException = enableUndefinedVariableException;
        return this;
    }

}

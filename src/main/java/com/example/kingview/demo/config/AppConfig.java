/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Properties;

/**
 * 中文：凭据与配置的集中读取入口——把原先硬编码在源码里的口令（台账改状态、Excel 导入、清库提权）与数据库
 *     地址/账号/密码全部外置到 properties 文件。加载优先级（后者覆盖前者）：
 *       1) 打包内置 classpath:/app.properties（只有非敏感的默认值，敏感项留空）
 *       2) 运行目录下的 config/app.properties（真实值放这里，已被 .gitignore 排除）
 *       3) JVM 参数 -Dkingview.config=/绝对路径/app.properties（整份替换，便于一台机器放多个环境）
 *       4) 单项覆盖：-Dkingview.<key>=value，或环境变量 KINGVIEW_<KEY>（key 中的 . 换成 _ 并大写）
 *     敏感项未配置时返回 null，调用方必须显式提示"未配置"，而不是回落到某个内置口令。
 * EN: Single entry point for credentials and settings — the formerly hard-coded PINs (ledger status edit,
 *     Excel import, wipe privilege) and the database URL/user/password now live in properties files.
 *     Load order (later wins):
 *       1) packaged classpath:/app.properties (non-sensitive defaults only, secrets left empty)
 *       2) config/app.properties next to the working directory (real values, excluded by .gitignore)
 *       3) JVM flag -Dkingview.config=/abs/path/app.properties (replaces the whole file set)
 *       4) per-key override via -Dkingview.&lt;key&gt;=value or env KINGVIEW_&lt;KEY&gt; (dots to underscores, upper case)
 *     A missing secret returns null and the caller must say "not configured" rather than fall back to a built-in PIN.
 */
public final class AppConfig {

    /** 中文：外部配置文件相对路径 / EN: Relative path of the external configuration file. */
    public static final String EXTERNAL_FILE = "config/app.properties";

    /** 中文：打包内置默认配置 / EN: Packaged default configuration. */
    private static final String CLASSPATH_FILE = "app.properties";

    private static final Properties PROPS = new Properties();

    /** 中文：实际加载到的文件（null 表示只用内置默认）/ EN: The file actually loaded (null when only the packaged defaults were used). */
    private static String loadedFrom;

    static {
        load();
    }

    private AppConfig() {
    }

    /**
     * 中文：按优先级加载配置；任何一层不存在或读失败都静默跳过，保证程序还能启动到"提示未配置"这一步。
     * EN: Loads the layers in order; a missing or unreadable layer is skipped silently so the app can still
     *     start and report "not configured".
     */
    private static void load() {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(CLASSPATH_FILE)) {
            if (in != null) {
                PROPS.load(in);
                loadedFrom = "classpath:" + CLASSPATH_FILE;
            }
        } catch (Exception e) {
            System.out.println("AppConfig :: read classpath defaults failed: " + e.getMessage());
        }

        File external = new File(EXTERNAL_FILE);
        String custom = System.getProperty("kingview.config");
        if (custom != null && !custom.trim().isEmpty()) {
            external = new File(custom.trim());
        }
        if (external.isFile()) {
            try (InputStream in = new FileInputStream(external)) {
                PROPS.load(in);
                loadedFrom = external.getAbsolutePath();
            } catch (Exception e) {
                System.out.println("AppConfig :: read " + external + " failed: " + e.getMessage());
            }
        }
    }

    /**
     * 中文：读一项配置（去首尾空白）；空串按"未配置"处理，返回 defaultValue。
     * EN: Reads one setting (trimmed); an empty value counts as not configured and yields defaultValue.
     */
    public static String get(String key, String defaultValue) {
        String value = PROPS.getProperty(key);
        if (isBlank(value)) {
            value = System.getProperty("kingview." + key);
        }
        if (isBlank(value)) {
            value = System.getenv(toEnvKey(key));
        }
        return isBlank(value) ? defaultValue : value.trim();
    }

    /** 中文：读一项配置，未配置返回 null / EN: Reads one setting, null when absent. */
    public static String get(String key) {
        return get(key, null);
    }

    /** 中文：该项是否已配置 / EN: Whether the key carries a value. */
    public static boolean isConfigured(String key) {
        return get(key) != null;
    }

    /**
     * 中文：口令比对——输入必须与任一已配置的 key 完全一致；未配置的 key 一律不匹配（避免"空口令即通过"）。
     *      比较前对输入做 trim，兼容输入法尾随空格。
     * EN: PIN check — the input must equal one of the configured keys exactly; an unconfigured key never matches
     *     (so an empty PIN can never pass). The input is trimmed first to tolerate trailing spaces.
     */
    public static boolean pinMatches(String input, String... keys) {
        if (input == null) {
            return false;
        }
        String value = input.trim();
        for (String key : keys) {
            String expected = get(key);
            if (expected != null && expected.equals(value)) {
                return true;
            }
        }
        return false;
    }

    /** 中文：这些口令项里是否至少配置了一项（用于区分"没配"和"输错了"）/ EN: Whether at least one PIN key is configured (distinguishes "not set" from "wrong input"). */
    public static boolean anyPinConfigured(String... keys) {
        for (String key : keys) {
            if (isConfigured(key)) {
                return true;
            }
        }
        return false;
    }

    /** 中文：配置来源描述，打印到控制台便于现场确认加载的是哪份文件 / EN: Where the settings came from, printed to the console for on-site checks. */
    public static String describeSource() {
        return loadedFrom == null ? "(only packaged defaults)" : loadedFrom;
    }

    /** 中文：把 a.b.c 转成环境变量名 A_B_C / EN: Turns a.b.c into the env var name A_B_C. */
    private static String toEnvKey(String key) {
        return "KINGVIEW_" + key.replace('.', '_').replace('-', '_').toUpperCase();
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

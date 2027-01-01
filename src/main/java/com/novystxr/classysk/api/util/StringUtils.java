package com.novystxr.classysk.api.util;

import ch.njol.skript.SkriptConfig;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.MatchResult;

public class StringUtils {
    public static String titleCase(@Nullable String input) {
        if (input == null) return "";
        return input.substring(0, 1).toUpperCase()+input.substring(1);
    }

    public static String getLowerCase(String value) {
        if (value == null) return null;
        return value.trim().toLowerCase(Locale.ENGLISH);
    }

    public static String formatList(Collection<?> objs) {
        return formatList(objs.toArray());
    }

    public static String formatList(Object[] objs) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < objs.length; i++) {
            builder.append(objs[i]);
            if (i != objs.length - 1) builder.append(", ");
        }
        return builder.toString();
    }

    public static String getLowerCase(MatchResult matchResult) {
        return getLowerCase(matchResult.group(0));
    }

    public static String getConfigLowerCase(String value) {
        if (value == null) return null;
        if (SkriptConfig.caseSensitive.value()) {
            return value.trim();
        }
        return value.trim().toLowerCase(Locale.ENGLISH);
    }

    public static String getConfigLowerCase(MatchResult matchResult) {
        if (matchResult == null) return null;
        return getConfigLowerCase(matchResult.group(0));
    }
}

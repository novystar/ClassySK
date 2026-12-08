package com.novystxr.classysk.api.util;

import ch.njol.skript.Skript;
import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.localization.Language;
import ch.njol.skript.registrations.Classes;
import ch.njol.util.*;
import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.classes.SubClassInfo;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.lang.converter.Converter;
import org.skriptlang.skript.lang.converter.ConverterInfo;
import org.skriptlang.skript.lang.converter.Converters;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

public class ReflectUtils {

    private static final Field acceptRegistrations;
    private static final Field quickAccessConverters;
    private static final Field converters;
    private static final Field classInfosByCodeName;
    private static final Field exactClassInfos;
    private static final Field superClassInfos;
    private static final Field classInfos;
    private static final Field localizedLanguage;

    static {
        try {
            acceptRegistrations = Skript.class.getDeclaredField("acceptRegistrations");
            acceptRegistrations.setAccessible(true);

            quickAccessConverters = Converters.class.getDeclaredField("QUICK_ACCESS_CONVERTERS");
            quickAccessConverters.setAccessible(true);

            converters = Converters.class.getDeclaredField("CONVERTERS");
            converters.setAccessible(true);

            classInfosByCodeName = Classes.class.getDeclaredField("classInfosByCodeName");
            classInfosByCodeName.setAccessible(true);

            exactClassInfos = Classes.class.getDeclaredField("exactClassInfos");
            exactClassInfos.setAccessible(true);

            superClassInfos = Classes.class.getDeclaredField("superClassInfos");
            superClassInfos.setAccessible(true);

            classInfos = Classes.class.getDeclaredField("classInfos");
            classInfos.setAccessible(true);

            localizedLanguage = Language.class.getDeclaredField("localizedLanguage");
            localizedLanguage.setAccessible(true);

        } catch (NoSuchFieldException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T extends AssignabilityBridge> void registerClassInfo(String name, Class<T> clazz) {
        if (Classes.getExactClassInfo(clazz) != null) return;
        name = StringUtils.getLowerCase(name);

        try {
            // create language node
            String languageKey = "types."+name+"classinstance";
            var localizedLanguageMap = (Map<String, String>) localizedLanguage.get(null);
            localizedLanguageMap.put(languageKey, StringUtils.titleCase(name) + " instance");

            // register the classinfo
            ClassInfo<T> info = new SubClassInfo<>(clazz, name);

            var classInfosByCodeNameMap = (Map<String, ClassInfo<?>>) classInfosByCodeName.get(null);
            classInfosByCodeNameMap.put(info.getCodeName(), info);

            var exactClassInfosMap = (Map<Class<?>, ClassInfo<?>>) exactClassInfos.get(null);
            exactClassInfosMap.put(clazz, info);

            // preemptively add to super class infos to avoid sorting
            var superClassInfosMap = (Map<Class<?>, ClassInfo<?>>) superClassInfos.get(null);
            superClassInfosMap.put(clazz, info);

            // add to the end of the classInfos list without sorting
            var classInfosArray = (ClassInfo<?>[]) classInfos.get(null);
            classInfos.set(null, ArrayUtils.add(classInfosArray, info));

        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static List<ConverterInfo<?, ?>> getConverters() {
        try {
            return (List<ConverterInfo<?, ?>>) converters.get(null);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked, removal")
    public static Map<Pair<Class<?>, Class<?>>, ConverterInfo<?, ?>> getQuickAccessConverters() {
        try {
            return (Map<Pair<Class<?>, Class<?>>, ConverterInfo<?, ?>>) quickAccessConverters.get(null);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static void allowRegistration() {
        try {
            acceptRegistrations.setBoolean(null, true);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static void disableRegistration() {
        try {
            acceptRegistrations.setBoolean(null, false);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <F, T> void registerConverter(Class<? extends F> fromType, Class<? extends T> toType, Converter<? extends F, ? extends T> converter) {
        if (!Converters.exactConverterExists(fromType, toType)) {
            removeFromQuickAccess(fromType, toType);
            allowRegistration();
            Converters.registerConverter((Class<F>) fromType, (Class<T>) toType, (Converter<F, T>) converter);
            disableRegistration();
        }
    }

    @SuppressWarnings("removal, SuspiciousMethodCalls")
    public static void removeFromQuickAccess(Class<?> fromType, Class<?> toType) {
        getQuickAccessConverters().remove(new Pair<>(fromType, toType));
    }

    public static void unregisterConverter(Class<?> fromType, Class<?> toType) {
        getConverters().removeIf(info -> info.getFrom() == fromType && info.getTo() == toType);
        removeFromQuickAccess(fromType, toType);
    }

    public static void unregisterAllFrom(Class<?> fromType, @Nullable Class<?> excludeTo) {
        getConverters().removeIf(info -> info.getFrom() == fromType && info.getTo() != excludeTo);
        getQuickAccessConverters().values().removeIf(info -> info == null || (info.getFrom() == fromType && info.getTo() != excludeTo));
    }

    public static void unregisterAllFrom(Class<?> fromType) {
        unregisterAllFrom(fromType, null);
    }

    public static void unregisterAllTo(Class<?> toType) {
        getConverters().removeIf(info -> info.getTo() == toType);
        getQuickAccessConverters().values().removeIf(info -> info != null && info.getTo() == toType);
    }

}

package com.novystxr.classysk.api.classes;

import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.util.ReflectUtils;

import java.util.*;

public class ClassManager {

    private static final Map<String, ClassIdentity> classes = new HashMap<>();
    static final Map<String, Set<ClassInstance>> instances = new HashMap<>();

    static final Map<String, Map<String, Object[]>> staticFieldValues = new HashMap<>();
    static final Map<String, Map<String, String[]>> staticFieldKeys = new HashMap<>();

    public static <T extends ClassInstance> T trackInstance(T instance) {
        Set<ClassInstance> instances = ClassManager.instances.computeIfAbsent(instance.name, key -> Collections.newSetFromMap(new WeakHashMap<>()));
        instances.add(instance);
        return instance;
    }

    /**
     * Handles static fields on a given class between reloads
     *
     * @param clazz The target class
     */
    public static void revalidateStaticFields(ClassIdentity clazz) {
        for (String fieldName : clazz.activeFieldNames()) {
            SkriptField field = clazz.getField(fieldName);
            // if field no longer exists remove it
            if (field == null || !field.isStatic()) {
                clazz.removeField(fieldName);
            } else { // otherwise convert to the new type without preserving stale values
                clazz.convertFieldInPlace(fieldName, field.type, false);
            }
        }
        clazz.setDefaults();
    }

    /**
     * Handles fields on all tracked instances of a given class between reloads
     * @param clazz The target class
     */
    public static void revalidateInstanceFields(ClassIdentity clazz) {
        // attempt to convert fields to the new class
        for (ClassInstance instance : clazz.instances()) {
            for (String fieldName : instance.activeFieldNames()) {
                SkriptField field = clazz.getField(fieldName);

                // if field no longer exists, skip it
                if (field == null || field.isStatic()) {
                    continue;
                }
                // attempt to convert, if failed the field is left in an illegal state which may have limited access.
                instance.convertFieldInPlace(fieldName, field.type(), true);
            }
        }
    }

    /**
     * Creates the converters necessary for implicit casting behavior.
     * <br> <br>
     * Registers converters from the {@link AssignabilityBridge bridge type}
     * of 'clazz' to that of every class in the inheritance stream.
     * <br> <br>
     * Each converter wraps the instance with a {@link com.novystxr.classysk.api.assignability.TypedInstanceWrapper wrapper type}
     * which is assignable to resulting bridge type.
     *
     * @param clazz The target class
     */
    public static void createWrapperConverters(ClassIdentity clazz) {
        Class<? extends AssignabilityBridge> bridgeType = clazz.getSubInterface();
        clazz.inheritanceStream().skip(1).forEach(target ->
            ReflectUtils.registerConverter(bridgeType, target.getSubInterface(),
                i -> i.wrap(target.name))
        );
    }

    /**
     * Registers a new class to the class manager, creating a corresponding {@link SubClassInfo ClassInfo} if one does not exist yet.
     * <br> <br>
     * Makes a new converter from the {@link AssignabilityBridge bridge type} of this class to {@link ClassInstance} allowing instances to be unwrapped.
     * This converter should *never* be removed, or wrapped instances could become stuck and unusable.
     * <br> <br>
     * Implicit casting converters should be created later on, after all classes have been registered using {@link ClassManager#createWrapperConverters(ClassIdentity)}
     *
     * @param clazz The class to register
     */
    public static void registerClass(ClassIdentity clazz) {
        String name = clazz.name;
        classes.put(name, clazz);

        Class<? extends AssignabilityBridge> bridgeClass = clazz.getSubInterface();
        ReflectUtils.registerClassInfo(name, bridgeClass);
        ReflectUtils.registerConverter(bridgeClass, ClassInstance.class, AssignabilityBridge::unwrap);
    }


    /**
     * Unregisters a class from the class manager.
     * All implicit wrapper converters from the {@link AssignabilityBridge bridge type} of this class are removed.
     *
     * @param name Name of the class to unregister
     */
    public static void unregisterClass(String name) {
        classes.remove(name);

        // unregister wrapper converters
        ReflectUtils.unregisterAllFrom(AssignabilityBridge.getSubInterface(name), ClassInstance.class);

    }

    public static ClassIdentity getClass(String name) {
        return classes.get(name);
    }

    /**
     * Gets a class of the specified class type.
     * If the class exists but isn't the correct type this method will return null.
     *
     * @param name Name of the class to get
     * @param type The class-type to compare against
     */
    @SuppressWarnings("unchecked")
    public static <T extends ClassIdentity> T getClass(String name, Class<T> type) {
        ClassIdentity identity = getClass(name);
        return type.isInstance(identity) ? (T) identity : null;
    }

    public static boolean classExists(String name) {
        return classes.containsKey(name);
    }

    /**
     * Checks if a class of the specified class type exists.
     * If the class exists but isn't the correct type this method will return false.
     *
     * @param name Name of the class to get
     * @param type The class-type to compare against
     */
    public static <T extends ClassIdentity> boolean classExists(String name, Class<T> type) {
        return type.isInstance(getClass(name));
    }

    public static Collection<ClassIdentity> getClasses() {
        return classes.values();
    }

}

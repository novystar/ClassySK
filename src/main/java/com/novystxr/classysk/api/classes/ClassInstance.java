package com.novystxr.classysk.api.classes;

import java.util.*;

import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.assignability.SubclassManager;
import com.novystxr.classysk.api.assignability.TypedInstanceWrapper;
import com.novystxr.classysk.api.fields.FieldHolder;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.util.StringUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;

public class ClassInstance implements FieldHolder, AssignabilityBridge {

    private static final SubclassManager<ClassInstance> subclassManager =
        new SubclassManager<>(ClassInstance.class, "subclass", String.class);

    public static Class<? extends ClassInstance> getSubclass(String name) {
        return subclassManager.getSubclass(name);
    }

    public static ClassInstance newInstance(String name) {
        return ClassManager.trackInstance(subclassManager.newInstance(name));
    }

    protected final String name;
    private final Map<String, TypedInstanceWrapper> wrappers = new HashMap<>();

    private final Map<String, Object[]> fieldValues = new HashMap<>();
    private final Map<String, String[]> fieldKeys = new HashMap<>();

    public ClassInstance(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public String getEffectiveName() {
        return StringUtils.titleCase(getName());
    }

    public ClassIdentity getParent() {
        return ClassManager.getClass(getName());
    }


    // FieldHolder
    @Override
    public Map<String, Object[]> fieldValues() {
        return fieldValues;
    }

    @Override
    public Map<String, String[]> fieldKeys() {
        return fieldKeys;
    }

    @Override
    public @Nullable SkriptField getField(String fieldName) {
        return getParent().getField(fieldName);
    }

    @Override
    public void setDefaults() {
        Event event = new ClassContextEvent(this);
        getParent().inheritanceStream().forEach(target -> target.fields.values().stream()
            .filter(field -> !field.isStatic() && !fieldExists(field.name))
            .forEach(field -> resetField(field.name, event))
        );
    }

    @Override
    public void resetField(String fieldName) {
        resetField(fieldName, new ClassContextEvent(this));
    }

    // AssignabilityBridge
    @Override
    public ClassInstance unwrap() {
        return this;
    }

    @Override
    public AssignabilityBridge wrap(String asName) {
        return wrappers.computeIfAbsent(asName, k -> TypedInstanceWrapper.newInstance(this, asName));
    }

}

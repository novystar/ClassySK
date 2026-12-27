package com.novystxr.classysk.api.classes;

import java.util.*;

import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.assignability.SubclassManager;
import com.novystxr.classysk.api.assignability.TypedInstanceWrapper;
import com.novystxr.classysk.api.fields.FieldHolder;
import com.novystxr.classysk.api.fields.SkriptField;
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

    public final String name;
    public final Map<String, Object[]> fieldValues = new HashMap<>();
    public final Map<String, String[]> fieldKeys = new HashMap<>();

    public ClassInstance(String name) {
        this.name = name;
    }

    @Override
    public Map<String, Object[]> fieldValues() {
        return fieldValues;
    }

    @Override
    public Map<String, String[]> fieldKeys() {
        return fieldKeys;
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

    @Override
    public @Nullable SkriptField getField(String fieldName) {
        return getParent().getField(fieldName);
    }

    @Override
    public ClassInstance unwrap() {
        return this;
    }

    private final Map<String, TypedInstanceWrapper> wrappers = new HashMap<>();

    @Override
    public AssignabilityBridge wrap(String asName) {
        return wrappers.computeIfAbsent(asName, k -> TypedInstanceWrapper.newInstance(this, asName));
    }

    public SkriptClass getParent() {
        return ClassManager.getClass(name);
    }

}

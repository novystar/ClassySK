package com.novystxr.classysk.api.classes;

import java.util.*;
import java.util.stream.Stream;

import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.ModifierHolder;
import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.fields.FieldHolder;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.methods.MethodHolder;
import com.novystxr.classysk.api.methods.MethodRegistry;
import com.novystxr.classysk.api.methods.MethodRegistry.MethodIdentifier;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.util.StringUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base version of a class-type used for registration, all other class-types extend this.
 */
public abstract class ClassIdentity implements MethodHolder, FieldHolder, ModifierHolder {

    protected final String name;
    private final Modifier[] modifiers;

    protected final MethodRegistry methodRegistry = new MethodRegistry();
    protected final Map<String, SkriptField> fields = new HashMap<>();

    public ClassIdentity(String name, Modifier[] modifiers) {
        this.name = name;
        this.modifiers = modifiers;
    }

    public abstract Stream<@NotNull SkriptInterface> implementsStream();

    public abstract SkriptClass getExtends();


    public boolean canBeAnonymous() {
        return false;
    }

    public ClassInstance createInstance(Event event) {
        ClassInstance newInstance = ClassInstance.newInstance(name);
        newInstance.setDefaults();
        return newInstance;
    }

    public Set<ClassInstance> instances() {
        return ClassManager.instances.computeIfAbsent(name, key ->
            Collections.newSetFromMap(new WeakHashMap<>()));
    }

    public Stream<ClassIdentity> inheritanceStream() {
        return extendsStream().mapMulti((c, cs) -> {
            cs.accept(c);
            c.implementsStream().forEach(cs);
        });
    }

    public Iterable<ClassIdentity> inheritanceIT() {
        return () -> inheritanceStream().iterator();
    }

    public Stream<? extends ClassIdentity> extendsStream() {
        return Stream.iterate(this, Objects::nonNull, ClassIdentity::getExtends);
    }

    public SkriptInterface[] getImplements() {
        return implementsStream().toArray(SkriptInterface[]::new);
    }

    public boolean inherits(@Nullable ClassIdentity otherClass) {
        return otherClass != null && inheritanceStream()
            .anyMatch(target -> target == otherClass);
    }

    public String getName() {
        return name;
    }

    public String getEffectiveName() {
        return StringUtils.titleCase(getName());
    }

    public ClassIdentity refresh() {
        return ClassManager.getClass(getName());
    }


    public Class<? extends AssignabilityBridge> getSubInterface() {
        return AssignabilityBridge.getSubInterface(name);
    }

    public Class<? extends ClassInstance> getSubclass() {
        return ClassInstance.getSubclass(name);
    }


    public boolean registerField(SkriptField field) {
        return fields.putIfAbsent(field.name, field) == null;
    }

    // FieldHolder
    @Override
    public Map<String, Object[]> fieldValues() {
        return ClassManager.staticFieldValues.computeIfAbsent(name, key -> new HashMap<>());
    }

    @Override
    public Map<String, String[]> fieldKeys() {
        return ClassManager.staticFieldKeys.computeIfAbsent(name, key -> new HashMap<>());
    }

    @Override
    public void setDefaults() {
        for (SkriptField field : fields.values()) {
            if (!field.isStatic()) {
                continue;
            } else if (!field.hasModifier(Modifier.CONST) && fieldExists(field.name)) {
                continue;
            }
            resetField(field.name);
        }
    }

    // MethodHolder
    @Override
    public MethodRegistry methodRegistry() {
        return methodRegistry;
    }

    @Override
    public Collection<SkriptMethod> getMethodsToImplement(int skip) {
        List<SkriptMethod> result = new ArrayList<>(); Set<MethodIdentifier> seen = new HashSet<>();
        inheritanceStream().skip(skip).forEach(target -> {
            for (SkriptMethod method : target.methodRegistry.getMethods())
                if (seen.add(method.identifier) && method.hasModifier(Modifier.ABSTRACT)) result.add(method);
        });
        return result;
    }

    // ModifierHolder
    @Override
    public Modifier[] modifiers() {
        return modifiers;
    }

}
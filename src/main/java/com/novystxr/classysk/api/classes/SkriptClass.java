package com.novystxr.classysk.api.classes;

import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.methods.MethodParser.ParsedMethodReference;
import com.novystxr.classysk.api.methods.MethodRegistry.MethodIdentifier;
import com.novystxr.classysk.api.methods.SkriptMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.stream.Stream;

/**
 * The class-type associated with the 'class' structure.
 * This class-type is concrete and instantiable and permits both extending and implementing from the user.
 */
public class SkriptClass extends ClassIdentity {
    private final String extend;
    private final String[] implement;

    public SkriptClass(String name, Modifier[] modifiers, String extend, String... implement) {
        super(name, modifiers);
        this.extend = extend;
        this.implement = implement;
    }

    public ClassInstance createInstance(Event event) {
        ClassInstance newInstance = ClassInstance.newInstance(name);
        newInstance.setDefaults();
        return newInstance;
    }

    @Override
    public SkriptClass getExtends() {
        return extend != null ? ClassManager.getClass(extend, SkriptClass.class) : null;
    }

    @Override
    public Stream<@NotNull SkriptInterface> implementsStream() {
        return Arrays.stream(implement)
            .map(name -> ClassManager.getClass(name, SkriptInterface.class))
            .filter(Objects::nonNull);
    }

    public Set<ClassInstance> instances() {
        return ClassManager.instances.computeIfAbsent(name, key ->
            Collections.newSetFromMap(new WeakHashMap<>()));
    }

    @Override
    public SkriptField getField(String key) {
        return fields.containsKey(key) ? fields.get(key) : inheritanceStream().skip(1)
            .map(target -> target.fields.get(key))
            .filter(Objects::nonNull)
            .filter(field -> !field.isStatic())
            .findFirst().orElse(null);
    }

    @Override
    public SkriptMethod getExactMethod(MethodIdentifier identifier) {
        return getExactMethod(identifier, 0);
    }

    public SkriptMethod getExactMethod(MethodIdentifier identifier, int skip) {
        if (identifier.isStatic()) return skip == 0 ? methodRegistry.getExactMethod(identifier) : null;
        return inheritanceStream().skip(skip)
            .map(target -> target.methodRegistry.getExactMethod(identifier))
            .filter(Objects::nonNull)
            .findFirst().orElse(null);
    }


    public Collection<SkriptMethod> getMethodsToImplement(int skip) {
        List<SkriptMethod> result = new ArrayList<>(); Set<MethodIdentifier> seen = new HashSet<>();
        inheritanceStream().skip(skip).forEach(target -> {
            for (SkriptMethod method : target.methodRegistry.getMethods())
                if (seen.add(method.identifier) && method.hasModifier(Modifier.ABSTRACT)) result.add(method);
        });
        return result;
    }


    @Override
    public SkriptMethod[] getCandidates(ParsedMethodReference reference) {
        if (reference.isStatic()) {
            return methodRegistry.getOverloadCandidates(reference).toArray(SkriptMethod[]::new);
        } else {
            List<SkriptMethod> result = new ArrayList<>(); Set<MethodIdentifier> seen = new HashSet<>();
            inheritanceStream().forEach(target -> {
                for (SkriptMethod method : target.methodRegistry.getOverloadCandidates(reference))
                    if (seen.add(method.identifier)) result.add(method);
            });
            return result.toArray(SkriptMethod[]::new);
        }
    }
}

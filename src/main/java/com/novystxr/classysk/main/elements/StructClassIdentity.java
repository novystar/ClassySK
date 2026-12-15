package com.novystxr.classysk.main.elements;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.log.SkriptLogger;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.methods.MethodRegistry;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.jetbrains.annotations.NotNull;
import org.skriptlang.skript.lang.structure.Structure;

import java.util.*;

public abstract class StructClassIdentity<T extends ClassIdentity> extends Structure {

    protected T product;

    protected String name;
    protected Node node;

    protected final List<EffField> fieldSyntaxes = new ArrayList<>();
    protected final List<SecMethod> methodSyntaxes = new ArrayList<>();

    protected boolean unregister() {
        ClassManager.unregisterClass(name);
        return false;
    }

    protected boolean checkCyclic() {
        Set<ClassIdentity> matches = new HashSet<>();
        return product.inheritanceStream()
            .anyMatch(target -> !matches.add(target));
    }

    protected boolean parseDefaults() {
        for (EffField field : fieldSyntaxes) {
            if (!field.parseDefault()) return false;
        }
        for (SecMethod method : methodSyntaxes) {
            if (!method.parseDefaults()) return false;
        }
        SkriptLogger.setNode(node);
        return true;
    }

    protected boolean checkFieldDuplicates(ClassIdentity target) {
        for (EffField field : fieldSyntaxes) {
            SkriptLogger.setNode(field.getNode());

            if (target.fieldExists(field.name)) {
                Skript.error("Field names must be unique to any super classes.");
                return false;
            }
        }
        SkriptLogger.setNode(node);
        return true;
    }

    protected boolean validateOverrides(@NotNull MethodRegistry registry) {
        Collection<SkriptMethod> abstractMethods = registry.getAbstract();
        for (SecMethod methodSyntax : methodSyntaxes) {
            SkriptLogger.setNode(methodSyntax.getNode());

            SkriptMethod method = methodSyntax.method;
            SkriptMethod overridden = registry.getExactMethod(method.identifier);

            if (overridden == null) {
                if (method.hasModifier(Modifier.OVERRIDE)) {
                    Skript.error("This method does not override any from it's extending class");
                    return false;
                }
                continue;
            }
            abstractMethods.remove(overridden);

            if (!method.validateOverride(overridden)) {
                return false;
            }
        }
        SkriptLogger.setNode(node);
        if (!abstractMethods.isEmpty()) {
            Skript.error("%s abstract method(s) were not implemented.", abstractMethods.size());
            return false;
        }
        return true;
    }

    @Override
    public void unload() {
        unregister();
    }
}

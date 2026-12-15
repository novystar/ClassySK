package com.novystxr.classysk.main.elements;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.log.SkriptLogger;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.skriptlang.skript.lang.structure.Structure;

import java.util.*;

public abstract class StructClassIdentity extends Structure {
    protected String name;
    protected Node node;

    protected final List<EffField> fieldSyntaxes = new ArrayList<>();
    protected final List<SecMethod> methodSyntaxes = new ArrayList<>();

    protected boolean unregister() {
        ClassManager.unregisterClass(name);
        return false;
    }

    protected boolean checkCyclic(ClassIdentity product) {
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
        for (EffField fieldSyntax : fieldSyntaxes) {
            SkriptLogger.setNode(fieldSyntax.getNode());

            SkriptField field = target.getField(fieldSyntax.name);
            if (field != null && !field.isStatic()) {
                Skript.error("Field names must be unique to any super classes.", StringUtils.titleCase(field.origin));
                return false;
            }
        }
        SkriptLogger.setNode(node);
        return true;
    }

    @Override
    public void unload() {
        unregister();
    }
}

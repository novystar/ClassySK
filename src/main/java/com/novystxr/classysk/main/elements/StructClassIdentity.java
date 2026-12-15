package com.novystxr.classysk.main.elements;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.log.SkriptLogger;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.skriptlang.skript.lang.structure.Structure;

import java.util.*;

import static com.novystxr.classysk.api.util.StringUtils.titleCase;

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
            SkriptField field = target.getField(fieldSyntax.name);
            if (field != null) {
                SkriptLogger.setNode(fieldSyntax.getNode());
                Skript.error("Field '%s' already exists on class '%s'", field.name, titleCase(field.origin));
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

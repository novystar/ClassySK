package com.novystxr.classysk.main.elements;

import ch.njol.skript.config.Node;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.classes.ClassManager;
import org.skriptlang.skript.lang.structure.Structure;

import java.util.*;

public abstract class StructClassIdentity<T extends ClassIdentity> extends Structure {
    protected String name;
    protected Node node;

    protected T product;

    protected final List<ClassSyntax<?>> syntaxes = new ArrayList<>();

    protected boolean unregister() {
        ClassManager.unregisterClass(name);
        return false;
    }

    @Override
    public void unload() {
        unregister();
    }
}

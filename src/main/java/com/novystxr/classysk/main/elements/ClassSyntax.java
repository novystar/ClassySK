package com.novystxr.classysk.main.elements;

import ch.njol.skript.config.Node;
import com.novystxr.classysk.api.AccessModifiable;
import com.novystxr.classysk.api.classes.ClassIdentity;

public interface ClassSyntax<T extends AccessModifiable> {
    boolean parseDefaults();

    T getProduct();
    T getProductForClass(ClassIdentity clazz);

    Node getNode();

    default boolean isStatic() {
        return getProduct().isStatic();
    }
}

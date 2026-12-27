package com.novystxr.classysk.main.elements;

import ch.njol.skript.config.Node;
import com.novystxr.classysk.api.AccessModifiable;

public interface ClassSyntax {
    boolean parseDefaults();
    AccessModifiable getProduct();

    Node getNode();

    default boolean isStatic() {
        return getProduct().isStatic();
    }
}

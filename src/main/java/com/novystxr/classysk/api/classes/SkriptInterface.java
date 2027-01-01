package com.novystxr.classysk.api.classes;

import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.fields.SkriptField;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

/**
 * The class type associated with the 'interface' structure. Does not currently support any form of inheritance by itself.
 */
public class SkriptInterface extends ClassIdentity {

    public SkriptInterface(String name) {
        super(name, Modifier.none());
    }

    @Override
    public boolean canBeAnonymous() {
        return true;
    }

    @Override
    public Stream<@NotNull SkriptInterface> implementsStream() {
        return Stream.empty();
    }

    @Override
    public SkriptClass getExtends() {
        return null;
    }

    @Override
    public @Nullable SkriptField getField(String fieldName) {
        return fields.get(fieldName);
    }
}

package com.novystxr.classysk.api.classes;

import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.classes.Parser;
import com.novystxr.classysk.main.elements.Types;
import org.jetbrains.annotations.Nullable;

import java.util.regex.Pattern;

public class SubClassInfo<T> extends ClassInfo<T> {
    private final String name;

    @SuppressWarnings("unchecked")
    public SubClassInfo(Class<T> c, String name) {
        super(c, name + "classinstance");

        user(name + " instances?");
        serializeAs(ClassInstance.class);
        parser((Parser<? extends T>) Types.classParser);

        this.name = name;
    }

    @Override
    public Pattern @Nullable [] getUserInputPatterns() {
        if (ClassManager.classExists(name)) {
            return super.getUserInputPatterns();
        }
        return null;
    }
}

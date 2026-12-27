package com.novystxr.classysk.api.classes;

import ch.njol.skript.lang.parser.ParserInstance;
import com.novystxr.classysk.main.elements.ClassSyntax;
import org.jetbrains.annotations.Nullable;

public class ClassContextData extends ParserInstance.Data {

    public static @Nullable SkriptClass getContextClass(ParserInstance parser) {
        return parser.getData(ClassContextData.class).contextClass;
    }

    public ClassContextData(ParserInstance parserInstance) {
        super(parserInstance);
    }

    public void clear() {
        this.contextClass = null;
        this.contextSyntax = null;
    }

    public SkriptClass contextClass;
    public ClassSyntax contextSyntax;
}

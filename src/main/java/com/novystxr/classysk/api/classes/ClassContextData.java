package com.novystxr.classysk.api.classes;

import ch.njol.skript.lang.SectionSkriptEvent;
import ch.njol.skript.lang.parser.ParserInstance;
import com.novystxr.classysk.main.elements.ClassSyntax;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.jetbrains.annotations.Nullable;

public class ClassContextData extends ParserInstance.Data {

    public static ClassContextData get() {
        return get(ParserInstance.get());
    }

    public static ClassContextData get(ParserInstance parser) {
        ClassContextData data = ParserInstance.get().getData(ClassContextData.class);

        if (parser.getCurrentStructure() instanceof SectionSkriptEvent ske && ske.getSection() instanceof SecMethod method) {
            data.contextClass = method.contextClass;
            data.contextSyntax = method;
        }
        return data;
    }

    public ClassContextData(ParserInstance parserInstance) {
        super(parserInstance);
    }

    public void clear() {
        this.contextClass = null;
        this.contextSyntax = null;
    }

    public @Nullable SkriptClass contextClass;
    public @Nullable ClassSyntax contextSyntax;
}

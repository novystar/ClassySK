package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.doc.*;
import ch.njol.skript.lang.Expression;
import ch.njol.skript.lang.SkriptParser;
import ch.njol.skript.lang.util.SimpleExpression;
import ch.njol.util.Kleenean;
import ch.njol.util.coll.CollectionUtils;
import com.novystxr.classysk.api.classes.*;
import com.novystxr.classysk.main.elements.ClassSyntax;
import com.novystxr.classysk.api.classes.ClassContextHolder;
import com.novystxr.classysk.api.classes.ClassInstance;
import com.novystxr.classysk.api.classes.ClassIdentity;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.DefaultSyntaxInfos;
import org.skriptlang.skript.registration.SyntaxRegistry;

@Name("Self")
@Keywords({"current instance", "this instance"})
@Description("Only available in non-static methods. Refers to the current class instance from whatever method is running it, Allowing your code to behave differently depending on what instance is running it.")
@Example("""
    class MyClass:
    \tprivate counter: integer
    
    \tpublic getCount() :: integer:
    \t\treturn self::counter

    \tpublic increaseCounter():
    \t\tadd 1 to self::counter
    """)
@Since("1.0.0")
public class ExprSelf extends SimpleExpression<Object> implements ClassContextHolder {
    public static void register(SyntaxRegistry registry) {
        registry.register(
            SyntaxRegistry.EXPRESSION,
            DefaultSyntaxInfos.Expression.builder(ExprSelf.class, Object.class)
                .addPatterns("self", "(this|[the] current) instance")
                .supplier(ExprSelf::new)
                .build()
        );
    }

    protected ClassIdentity clazz;

    @Override
    public boolean init(Expression<?>[] expressions, int matchedPattern, Kleenean isDelayed, SkriptParser.ParseResult parseResult) {
        ClassContextData data = ClassContextData.get();

        clazz = data.contextClass;
        ClassSyntax<?> method = data.contextSyntax;

        if (clazz == null) {
            Skript.error("'%s' can only be used inside a class", toString(null, false));
            return false;
        }
        if (method != null && method.isStatic()) {
            Skript.error("'%s' can't be used from a static context", toString(null, false));
            return false;
        }
        return true;
    }

    @Override
    protected ClassInstance @Nullable [] get(Event event) {
        if (event instanceof ClassContextEvent e) {
            ClassInstance instance = e.instance;
            if (instance == null) return null;

            return CollectionUtils.array(instance);
        }
        return null;
    }

    @Override
    public ClassIdentity getContextClass() {
        return clazz;
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public Class<? extends ClassInstance> getReturnType() {
        return clazz.getSubclass();
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "self";
    }
}

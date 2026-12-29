package com.novystxr.classysk.main.elements.methods;

import ch.njol.skript.Skript;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.*;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.util.ClassInfoReference;
import ch.njol.util.Kleenean;
import com.novystxr.classysk.Classysk;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.methods.MethodEvent;
import com.novystxr.classysk.api.methods.MethodParser;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.methods.SkriptMethod.MethodArgument;
import com.novystxr.classysk.api.util.DefaultValue;
import com.novystxr.classysk.api.util.ExprUtils;
import com.novystxr.classysk.main.elements.ClassSyntax;
import com.novystxr.classysk.api.util.StringUtils;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

import java.util.List;
import java.util.Locale;

import static ch.njol.util.coll.CollectionUtils.array;

@Name("Method")
@Keywords("function")
@Description({
    "Methods are functions belonging to a specific class. The signature is very similar to that of regular functions.",
    "See the [**Official Wiki**](https://github.com/novystar/ClassySK/wiki/Tutorials%3A-Methods-%26-Access-Modifiers) for more information."
})
@Example("""
    class Example:
    \tpublic points: number
    
    \tprivate static sayMessage(message: text):
    \t\tbroadcast {_message} # our message argument is available in '{_message}'
    
    \tpublic giveApple(amount: number) :: item:
    \t\treturn {_amount} of apple
    
    \tpublic getPoints() returns number:
    \t\treturn self::points
    """)
@Example("""
    Counter::increment(1)
    set {_count} to Counter::getValue()
    """)
@Example("""
    {_myClass}::setPlayer(player)
    set {_player} to {_myClass}::getPlayer()
    """)
@Since("1.0.0")
public class SecMethod extends EffectSection implements ClassSyntax<SkriptMethod>, ReturnHandler<Object> {

    public static void register(SyntaxRegistry registry) {
        //noinspection ThrowableInstanceNeverThrown
        Skript.exception(new IllegalStateException("SecMethod should not be registered"));

        registry.register(SyntaxRegistry.SECTION, INFO);
    }

    public static SyntaxInfo<SecMethod> ANONYMOUS_INFO = SyntaxInfo.builder(SecMethod.class)
        .addPattern("[:public|:protected|:private] [override] <"+ Classysk.NAME_PATTERN +">\\([<.+>]\\) [(\\:\\:|returns|->) %-*classinfo%]")
        .supplier(SecMethod::new)
        .build();

    public static SyntaxInfo<SecMethod> INTERFACE_INFO = SyntaxInfo.builder(SecMethod.class)
        .addPattern("[public] [:default|:static|abstract] [:final] <"+ Classysk.NAME_PATTERN +">\\([<.+>]\\) [(\\:\\:|returns|->) %-*classinfo%]")
        .supplier(SecMethod::new)
        .build();

    public static SyntaxInfo<SecMethod> INFO = SyntaxInfo.builder(SecMethod.class)
        .addPattern("(:public|:protected|:private) [:final] [:static|:abstract|:override] <"+ Classysk.NAME_PATTERN +">\\([<.+>]\\) [(\\:\\:|returns|->) %-*classinfo%]")
        .supplier(SecMethod::new)
        .build();

    private SectionNode sectionNode;
    public SkriptMethod method;

    public ClassIdentity contextClass;

    @Override
    public boolean init(Expression<?>[] exprs, int pattern, Kleenean isDelayed, ParseResult result, SectionNode sectionNode, List<TriggerItem> triggerItems) {
        Modifier[] modifiers = Modifier.collect(result.tags);

        boolean returnPlural = false;
        Class<?> returnType = null;

        if (exprs[0] != null) {
            ClassInfoReference reference = ExprUtils.getClassRef(exprs[0]);
            returnPlural = reference.isPlural().isTrue();
            returnType = reference.getClassInfo().getC();
        }
        String methodName = StringUtils.getConfigLowerCase(result.regexes.get(0));

        MethodArgument[] args;
        if (result.regexes.size() == 2) {
            args = MethodParser.parseArguments(result.regexes.get(1).group());
            if (args == null) {
                return false;
            }
        } else {
            args = new MethodArgument[0];
        }

        this.method = new SkriptMethod(methodName, args, modifiers, returnType, returnPlural);
        this.sectionNode = sectionNode;
        return true;
    }

    public boolean validateModifiers() {
        Modifier[] modifiers = method.modifiers;
        if (modifiers[2] == Modifier.FINAL && modifiers[1] != null && modifiers[1] != Modifier.OVERRIDE) {
            Skript.error("Modifier 'final' cannot be combined with '%s'.", modifiers[1].name().toLowerCase(Locale.ENGLISH));
            return false;
        }
        if (modifiers[1] == Modifier.ABSTRACT && sectionNode != null) {
            Skript.error("Abstract methods cannot have a body.");
            return false;
        }
        if (modifiers[1] != Modifier.ABSTRACT && sectionNode == null) {
            Skript.error("This method has no body. If you meant to leave it unimplemented, mark it as 'abstract'.");
            return false;
        }
        if (modifiers[1] == Modifier.ABSTRACT && modifiers[0] == Modifier.PRIVATE) {
            Skript.error("A private method can't be overridden, so it cannot be abstract.");
            return false;
        }
        if (modifiers[0] == Modifier.PRIVATE && modifiers[2] == Modifier.FINAL) {
            Skript.warning("Modifier 'final' is redundant in private methods.");
        }
        return true;
    }

    @Override
    public boolean parseDefaults() {
        for (MethodArgument arg : method.arguments) {
            DefaultValue<?> defaultValue = arg.defaultValue();
            if (defaultValue != null && !defaultValue.parse()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public SkriptMethod getProduct() {
        return method;
    }

    @Override
    public SkriptMethod getProductForClass(ClassIdentity clazz) {
        this.contextClass = clazz;
        if (method.origin == null) method.origin = contextClass.getName();
        return method;
    }

    public void loadTrigger() {
        if (sectionNode != null) {
            method.trigger = method.type() == null
                ? loadCode(sectionNode, "method body", MethodEvent.class)
                : loadReturnableSectionCode(sectionNode, "method body", array(MethodEvent.class));
        }
    }

    @Override
    public @Nullable TriggerItem walk(Event event) {
        throw new IllegalStateException();
    }

    @Override
    public void returnValues(Event event, Expression<?> value) {
        if (event instanceof MethodEvent methodEvent) {
            methodEvent.returnValues = value.getArray(event);
            if (value instanceof KeyProviderExpression<?> keyedValue && keyedValue.canReturnKeys()) {
                methodEvent.returnKeys = keyedValue.getArrayKeys(event);
            }
        }
    }

    @Override
    public boolean isSingleReturnValue() {
        return !method.isPlural;
    }

    @Override
    public @Nullable Class<?> returnValueType() {
        return method.type();
        }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "method declaration";
    }
}

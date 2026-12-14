package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Examples;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.classes.SkriptClass;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.util.ParserUtils;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.main.elements.StructClassIdentity;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.UnknownNullability;
import org.skriptlang.skript.lang.entry.EntryContainer;
import org.skriptlang.skript.registration.DefaultSyntaxInfos.Structure.NodeType;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

import static com.novystxr.classysk.Classysk.CLASSNAME_PATTERN;

@Name("Class")
@Description("Creates a class with the specified fields and methods, see the [**Official Wiki**](https://github.com/novystar/ClassySK/wiki/Tutorials%3A-Classes-%26-Fields) for more detail")
@Examples("""
    class PlayerStats:
    \tpublic kills: integer
    \tpublic deaths: integer
    \tpublic xp: number

    \tprivate static levelXP: number = 100

    \tpublic getRatio() :: number:
    \t\treturn self::kills/self::deaths

    \tpublic getRequiredXP() :: number:
    \t\tset {_levelXP} to PlayerStats::levelXP
    \t\treturn {_levelXP} - mod(self::xp, {_levelXP})

    \tpublic getLevel() :: number:
    \t\treturn 1 + floor(self::xp / PlayerStats::levelXP)
    """)
@Since("1.0.0")
public class StructClass extends StructClassIdentity<SkriptClass> {

    public static void register(SyntaxRegistry registry) {
        registry.register(
            SyntaxRegistry.STRUCTURE,
            SyntaxInfo.Structure.builder(StructClass.class)
                .addPattern("[:final|:abstract] class <"+ CLASSNAME_PATTERN +"> [extends:(extends|\\:) <" + CLASSNAME_PATTERN + ">]")
                .nodeType(NodeType.SECTION)
                .supplier(StructClass::new)
                .build()
        );
    }

    private SkriptClass product;
    private String extend;

    @Override
    public boolean init(Literal<?>[] args, int pattern, ParseResult result, @UnknownNullability EntryContainer entryContainer) {
        name = StringUtils.getLowerCase(result.regexes.getFirst());
        extend = result.hasTag("extends") ? StringUtils.getLowerCase(result.regexes.get(1)) : null;

        if (ClassManager.classExists(name)) {
            Skript.error("A class named '%s' already exists", name);
            return false;
        }
        product = new SkriptClass(name, Modifier.collect(result.tags), extend);

        for (Node node : entryContainer.getUnhandledNodes()) {
            var element = ParserUtils.parseNodeAsInfos(node, "Could not recognize entry: "+node.getKey(), EffField.INFO, SecMethod.INFO);
            if (element == null) return false;

            if (element instanceof EffField fieldSyntax) {
                String fieldName = fieldSyntax.name;
                if (product.registerField(fieldSyntax.withOrigin(name))) {
                    fieldSyntaxes.add(fieldSyntax);
                } else {
                    Skript.error("Field named '%s' already exists in this class", fieldName);
                    return false;
                }
            } else if (element instanceof SecMethod methodSyntax) {
                SkriptMethod method = methodSyntax.forClass(product);
                if (method.hasModifier(Modifier.ABSTRACT) && !product.hasModifier(Modifier.ABSTRACT)) {
                    Skript.error("Abstract methods can't be used here");
                    return false;
                } else if (method.hasModifier(Modifier.OVERRIDE) && extend == null) {
                    Skript.error("This class does not extend any other");
                    return false;
                } else if (product.registerMethod(method)) {
                    methodSyntaxes.add(methodSyntax);
                } else {
                    Skript.error("Method '%s' already exists in this class", method);
                    return false;
                }
            }
        }
        ClassManager.registerClass(product);
        if (checkCyclic()) {
            Skript.error("Cyclic inheritance is not allowed. (feeding back into itself)");
            return unregister();
        }
        this.node = getParser().getNode();
        return true;
    }

    @Override
    public boolean preLoad() {
        if (!parseDefaults()) return unregister();
        fieldSyntaxes.clear();

        ClassIdentity target = product.getExtends();
        if (target != null) {
            if (target.hasModifier(Modifier.FINAL)) {
                Skript.error("Can't extend a class that is final");
                return unregister();
            }
            if (target == product) {
                Skript.error("A class cannot extend itself");
                return unregister();
            }
            if (!validateOverrides(target)) {
                return unregister();
            }
        } else if (extend != null) {
            Skript.error("Class named '%s' does not exist", StringUtils.titleCase(extend));
            return unregister();
        }
        ClassManager.createWrapperConverters(product);
        ClassManager.revalidateStaticFields(product);
        ClassManager.revalidateInstanceFields(product);
        return true;
    }

    @Override
    public boolean load() {
        methodSyntaxes.forEach(SecMethod::loadTrigger);
        methodSyntaxes.clear();
        return true;
    }

    @Override
    public String toString(Event event, boolean debug) {
        return "class "+name;
    }
}
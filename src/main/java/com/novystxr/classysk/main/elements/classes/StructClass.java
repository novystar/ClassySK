package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Examples;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.classes.SkriptClass;
import com.novystxr.classysk.api.classes.SkriptInterface;
import com.novystxr.classysk.api.methods.MethodRegistry;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.util.ParserUtils;
import com.novystxr.classysk.main.elements.StructClassIdentity;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.UnknownNullability;
import org.skriptlang.skript.lang.entry.EntryContainer;
import org.skriptlang.skript.registration.DefaultSyntaxInfos.Structure.NodeType;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

import java.util.HashSet;
import java.util.Set;

import static com.novystxr.classysk.Classysk.CLASSNAME_LIST_PATTERN;
import static com.novystxr.classysk.Classysk.CLASSNAME_PATTERN;
import static com.novystxr.classysk.api.util.StringUtils.getLowerCase;
import static com.novystxr.classysk.api.util.StringUtils.titleCase;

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
                .addPattern("[:final|:abstract] class <"+ CLASSNAME_PATTERN + "> [ext:(extends|\\:) <" + CLASSNAME_PATTERN + ">] [impl:(implements|\\:\\:) <" + CLASSNAME_LIST_PATTERN + ">]")
                .nodeType(NodeType.SECTION)
                .supplier(StructClass::new)
                .build()
        );
    }

    private SkriptClass product;

    private String extend;
    private String[] implement;

    @Override
    public boolean init(Literal<?>[] args, int pattern, ParseResult result, @UnknownNullability EntryContainer entryContainer) {
        name = getLowerCase(result.regexes.getFirst());
        extend = result.hasTag("ext") ? getLowerCase(result.regexes.get(1)) : null;
        implement = result.hasTag("impl") ? getLowerCase(result.regexes.getLast()).split(",\\s*") : null;

        if (ClassManager.classExists(name)) {
            Skript.error("A class named '%s' already exists", name);
            return false;
        }
        product = new SkriptClass(name, Modifier.collect(result.tags), extend, implement);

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

        MethodRegistry unifiedRegistry = new MethodRegistry();
        if (extend != null) {
            SkriptClass target = ClassManager.getClass(extend, SkriptClass.class);
            if (target == null) {
                Skript.error("Class named '%s' does not exist", titleCase(extend));
                return unregister();
            }
            if (target.hasModifier(Modifier.FINAL)) {
                Skript.error("Can't extend a class that is final");
                return unregister();
            }
            if (target == product) {
                Skript.error("A class cannot extend itself");
                return unregister();
            }
            if (!checkFieldDuplicates(target)) {
                return unregister();
            }
            target.methodRegistry().copyAll(unifiedRegistry);
        }

        if (implement != null) {
            Set<String> interfaces = new HashSet<>();
            for (String impl : implement) {
                SkriptInterface target = ClassManager.getClass(impl, SkriptInterface.class);
                if (target == null) {
                    Skript.error("Interface named '%s' does not exist", titleCase(impl));
                    return unregister();
                }
                if (!interfaces.add(impl)) {
                    Skript.error("'implements' may not contain duplicate elements");
                    return unregister();
                }
                SkriptMethod duplicate = target.methodRegistry().copyAll(unifiedRegistry);
                if (duplicate != null) {
                    Skript.error("Method '%s' on %s conflicted with %s",
                        duplicate.identifier, target.getEffectiveName(), duplicate.contextClass.getEffectiveName());

                }
            }
        }
        if (!validateOverrides(unifiedRegistry))
            return unregister();

        fieldSyntaxes.clear();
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
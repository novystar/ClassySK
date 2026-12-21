package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Examples;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.log.SkriptLogger;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.classes.SkriptClass;
import com.novystxr.classysk.api.classes.SkriptInterface;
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

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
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
public class StructClass extends StructClassIdentity {
    public static void register(SyntaxRegistry registry) {
        registry.register(
            SyntaxRegistry.STRUCTURE,
            SyntaxInfo.Structure.builder(StructClass.class)
                .addPattern("[:final|:abstract] class <"+ CLASSNAME_PATTERN + "> [ext:(extends|\\:|->) <" + CLASSNAME_PATTERN + ">] [impl:(implements|\\:\\:) <" + CLASSNAME_LIST_PATTERN + ">]")
                .nodeType(NodeType.SECTION)
                .supplier(StructClass::new)
                .build()
        );
    }

    @Override
    public Priority getPriority() {
        return new Priority(100);
    }

    private SkriptClass product;

    private String extend;
    private String[] implement;

    @Override
    public boolean init(Literal<?>[] args, int pattern, ParseResult result, @UnknownNullability EntryContainer entryContainer) {
        name = getLowerCase(result.regexes.getFirst());
        extend = result.hasTag("ext") ? getLowerCase(result.regexes.get(1)) : null;
        implement = result.hasTag("impl") ? getLowerCase(result.regexes.getLast()).split(",\\s*") : new String[0];

        if (ClassManager.classExists(name)) {
            Skript.error("A class named '%s' already exists", name);
            return false;
        }
        product = new SkriptClass(name, Modifier.collect(result.tags), extend, implement);
        ClassManager.registerClass(product);
        this.node = getParser().getNode();
        return true;
    }

    @Override
    public boolean preLoad() {
        if (product.inheritanceStream().skip(1).anyMatch(c -> c == product)) {
            Skript.error("Cyclic inheritance is not allowed. (feeding back into itself)");
            return unregister();
        }

        for (Node node : node) {
            var element = ParserUtils.parseNodeAsInfos(node, "Could not recognize entry: "+node.getKey(), EffField.INFO, SecMethod.INFO);
            if (element == null) return unregister();

            if (element instanceof EffField fieldSyntax) {
                String fieldName = fieldSyntax.name;

                if (!product.registerField(fieldSyntax.withOrigin(name))) {
                    Skript.error("Field named '%s' already exists in this class", fieldName);
                    return unregister();
                }
                fieldSyntaxes.add(fieldSyntax);

            } else if (element instanceof SecMethod methodSyntax) {

                SkriptMethod method = methodSyntax.forClass(product);
                if (!methodSyntax.validateModifiers()) {
                    return unregister();
                }
                if (method.hasModifier(Modifier.ABSTRACT) && !product.hasModifier(Modifier.ABSTRACT)) {
                    Skript.error("Abstract methods can't be used here");
                    return unregister();
                }
                if (method.hasModifier(Modifier.OVERRIDE) && extend == null && implement.length == 0) {
                    Skript.error("This class does not extend or implement anything");
                    return unregister();
                }
                if (!product.registerMethod(method)) {
                    Skript.error("Method '%s' already exists in this class", method);
                    return unregister();
                }
                methodSyntaxes.add(methodSyntax);
            }
        }

        if (extend != null) {
            SkriptClass target = ClassManager.getClass(extend, SkriptClass.class);
            if (target == null) {
                Skript.error("Class named '%s' does not exist", titleCase(extend));
                return unregister();
            }
            if (target == product) {
                Skript.error("A class cannot extend itself");
                return unregister();
            }
            if (target.hasModifier(Modifier.FINAL)) {
                Skript.error("Class '%s' is final so it can't be extended", titleCase(extend));
                return unregister();
            }
        }

        Set<String> interfaces = new HashSet<>();
        for (String impl : implement) {
            if (!ClassManager.classExists(impl, SkriptInterface.class)) {
                Skript.error("Interface named '%s' does not exist", titleCase(impl));
                return unregister();
            }
            if (!interfaces.add(impl)) {
                Skript.error("'implements' may not contain duplicate elements");
                return unregister();
            }
        }
        ClassManager.createWrapperConverters(product);
        return true;
    }

    @Override
    public boolean load() {
        if (!checkMethodConflicts())
            return unregister();
        if (!validateOverrides())
            return unregister();
        if (!checkFieldDuplicates(product.getExtends()))
            return unregister();
        if (!parseDefaults())
            return unregister();

        ClassManager.revalidateStaticFields(product);
        ClassManager.revalidateInstanceFields(product);

        methodSyntaxes.forEach(SecMethod::loadTrigger);
        fieldSyntaxes.clear();
        methodSyntaxes.clear();
        return true;
    }

    @Override
    public String toString(Event event, boolean debug) {
        return "class "+name;
    }

    private boolean checkMethodConflicts() {
        for (SkriptInterface target : product.getImplements()) {
            for (SkriptMethod method : target.methodRegistry().getMethods()) {
                SkriptMethod duplicate = product.getExactMethod(method.identifier, 1);
                if (duplicate != null && duplicate != method) {
                    Skript.error("Method '%s' conflicted with '%s'", method, titleCase(duplicate.origin));
                    return false;
                }
            }
        }
        return true;
    }

    private boolean validateOverrides() {
        Collection<SkriptMethod> toImplement = // collect methods to implement, on abstract class none are required
            product.hasModifier(Modifier.ABSTRACT) ? List.of() : product.getMethodsToImplement(1);

        for (SecMethod methodSyntax : methodSyntaxes) {
            SkriptLogger.setNode(methodSyntax.getNode());

            SkriptMethod method = methodSyntax.method;
            SkriptMethod overridden = product.getExactMethod(method.identifier, 1);

            if (overridden == null) {
                if (method.hasModifier(Modifier.OVERRIDE)) {
                    Skript.error("%s does not override a method from an interface or super class", method);
                    return false;
                }
                continue;
            }
            toImplement.remove(overridden);

            if (!method.validateOverride(overridden)) {
                return false;
            }
        }
        SkriptLogger.setNode(node);
        if (!toImplement.isEmpty()) {
            Skript.error("The following abstract methods were not implemented: %s", StringUtils.formatList(toImplement));
            return false;
        }
        return true;
    }
}
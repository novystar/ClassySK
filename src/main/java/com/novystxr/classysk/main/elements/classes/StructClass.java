package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.doc.Description;
import ch.njol.skript.doc.Examples;
import ch.njol.skript.doc.Name;
import ch.njol.skript.doc.Since;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.log.SkriptLogger;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.SkriptClass;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.classes.ClassContextData;
import com.novystxr.classysk.api.util.ParserUtils;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.main.elements.ClassSyntax;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.UnknownNullability;
import org.skriptlang.skript.lang.entry.EntryContainer;
import org.skriptlang.skript.lang.structure.Structure;
import org.skriptlang.skript.registration.DefaultSyntaxInfos.Structure.NodeType;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

import java.util.*;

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
public class StructClass extends Structure {

    public static void register(SyntaxRegistry registry) {
        registry.register(
            SyntaxRegistry.STRUCTURE,
            SyntaxInfo.Structure.builder(StructClass.class)
                .addPattern("[:final|:abstract] class <"+ CLASSNAME_PATTERN +"> [extends:(extends|\\:) <" + CLASSNAME_PATTERN + ">]")
                .nodeType(NodeType.BOTH)
                .supplier(StructClass::new)
                .build()
        );
    }

    private final List<ClassSyntax> syntaxes = new ArrayList<>();
    private SkriptClass newClass;

    private String name;
    private String extendsName;
    private Node node;

    @Override
    public Priority getPriority() {
        return new Priority(100);
    }

    @Override
    public boolean init(Literal<?>[] args, int pattern, ParseResult result, @UnknownNullability EntryContainer entryContainer) {
        if (entryContainer == null) return false;
        name = StringUtils.getLowerCase(result.regexes.getFirst());
        extendsName = result.hasTag("extends") ? StringUtils.getLowerCase(result.regexes.get(1)) : null;

        if (ClassManager.classExists(name)) {
            Skript.error("A class named '%s' already exists", name);
            return false;
        }
        newClass = new SkriptClass(name, extendsName, Modifier.collect(result.tags));
        ClassManager.registerClass(newClass);

        this.node = getParser().getNode();
        return true;
    }

    @Override
    public boolean preLoad() {
        if (newClass.inheritanceStream().skip(1).anyMatch(target -> target == newClass)) {
            Skript.error("Cyclic inheritance is not allowed. (feeding back into itself)");
            return unregister();
        }

        for (Node node : node) {
            var element = ParserUtils.parseNodeAsInfos(node, "Could not recognize entry: "+node.getKey(), EffField.INFO, SecMethod.INFO);

            if (element instanceof EffField effField) {
                String fieldName = effField.name;
                if (newClass.fields.putIfAbsent(fieldName, effField.withOrigin(name)) == null) {
                    syntaxes.add(effField);
                } else {
                    Skript.error("Field named '"+fieldName+"' already exists in this class");
                    return unregister();
                }
            } else if (element instanceof SecMethod secMethod) {
                if (secMethod.result.hasModifier(Modifier.ABSTRACT) && !newClass.hasModifier(Modifier.ABSTRACT)) {
                    Skript.error("Abstract methods can't be used here");
                    return unregister();
                }
                if (secMethod.result.hasModifier(Modifier.OVERRIDE) && extendsName == null) {
                    Skript.error("This class does not extend any other");
                    return unregister();
                }
                if (secMethod.register(newClass)) {
                    syntaxes.add(secMethod);
                } else {
                    Skript.error("Method with that signature already exists in this class");
                    return unregister();
                }
            } else {
                return unregister();
            }
        }
        SkriptClass target = newClass.getExtends();
        if (target != null) {
            if (target.hasModifier(Modifier.FINAL)) {
                Skript.error("Can't extend a class that is final");
                return unregister();
            }
            if (target == newClass) {
                Skript.error("A class cannot extend itself");
                return unregister();
            }
        } else if (extendsName != null) {
            Skript.error("Class named '%s' does not exist", StringUtils.titleCase(newClass.extendsName));
            return unregister();
        }
        ClassManager.createWrapperConverters(newClass);
        return true;
    }

    @Override
    public boolean load() {
        ClassContextData data = ClassContextData.get();
        data.contextClass = newClass;

        // parse defaults after all classes are registered
        for (ClassSyntax syntax : syntaxes) {
            data.contextSyntax = syntax;
            if (!syntax.parseDefaults())
                return unregister();
        }
        SkriptClass target = newClass.getExtends();
        if (target != null && !validateOverrides(target)) {
            return unregister();
        }
        // load method code
        for (ClassSyntax syntax : syntaxes) {
            if (syntax instanceof SecMethod method) {
                data.contextSyntax = syntax;
                data.contextClass = newClass;
                method.loadTrigger();
            }
        }
        data.clear();

        ClassManager.revalidateFields(newClass);
        syntaxes.clear();
        return true;
    }

    @Override
    public void unload() {
        unregister();
    }

    private boolean unregister() {
        ClassManager.unregisterClass(name);
        return false;
    }

    private boolean validateOverrides(@NotNull SkriptClass target) {
        List<SkriptMethod> abstractMethods = target.methodRegistry.getAbstract();
        for (ClassSyntax syntax : syntaxes) {
            SkriptLogger.setNode(syntax.getNode());

            if (syntax instanceof EffField field && target.getField(field.name) != null) {
                Skript.error("Field names must be unique to any super classes.");
                return false;
            }
            if (syntax instanceof SecMethod methodSyntax) {
                SkriptMethod method = methodSyntax.result;
                SkriptMethod overridden = target.getExactMethod(method.identifier);

                if (overridden == null) {
                    if (method.hasModifier(Modifier.OVERRIDE)) {
                        Skript.error("This method does not override any from it's extending class");
                        return false;
                    }
                    continue;
                }
                abstractMethods.remove(overridden);

                if (!method.validateOverride(overridden)) {
                    return false;
                }
            }
        }
        SkriptLogger.setNode(node);
        if (!abstractMethods.isEmpty()) {
            Skript.error("%s abstract method(s) from the super class were not implemented.", abstractMethods.size());
            return false;
        }
        return true;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString(Event event, boolean debug) {
        return "Class "+name;
    }
}
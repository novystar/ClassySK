package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import com.novystxr.classysk.Classysk;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassContextData;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.classes.SkriptInterface;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.util.ParserUtils;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.main.elements.ClassSyntax;
import com.novystxr.classysk.main.elements.StructClassIdentity;
import com.novystxr.classysk.main.elements.fields.EffField;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.skriptlang.skript.lang.entry.EntryContainer;
import org.skriptlang.skript.registration.DefaultSyntaxInfos;
import org.skriptlang.skript.registration.DefaultSyntaxInfos.Structure.NodeType;
import org.skriptlang.skript.registration.SyntaxRegistry;

public class StructInterface extends StructClassIdentity<SkriptInterface> {

    public static void register(SyntaxRegistry registry) {
        registry.register(SyntaxRegistry.STRUCTURE, DefaultSyntaxInfos.Structure.builder(StructInterface.class)
            .addPattern("interface <" + Classysk.CLASSNAME_PATTERN + ">")
            .nodeType(NodeType.SECTION)
            .supplier(StructInterface::new)
            .build()
        );
    }

    @Override
    public Priority getPriority() {
        return new Priority(100);
    }

    @Override
    public boolean init(Literal<?>[] args, int pattern, ParseResult result, @UnknownNullability EntryContainer entryContainer) {
        name = StringUtils.getLowerCase(result.regexes.getFirst());
        product = new SkriptInterface(name);

        ClassManager.registerClass(product);
        node = getParser().getNode();
        return true;
    }

    @Override
    public boolean preLoad() {
        for (Node node : node) {
            var element = ParserUtils.parseNodeAsInfos(node, "Could not recognize entry: "+node.getKey(), SecMethod.INTERFACE_INFO, EffField.INTERFACE_INFO);
            if (element instanceof EffField fieldSyntax) {
                SkriptField field = fieldSyntax.getProductForClass(product);
                field.addModifiers(Modifier.PUBLIC, Modifier.STATIC);

                if (!product.registerField(field)) {
                    Skript.error("Field named '%s' already exists in this interface", fieldSyntax.name);
                    return unregister();
                }
                syntaxes.add(fieldSyntax);
            } else if (element instanceof SecMethod methodSyntax) {
                SkriptMethod method = methodSyntax.getProductForClass(product);

                method.addModifiers(Modifier.PUBLIC);
                if (method.modifiers[1] == null) method.addModifiers(Modifier.ABSTRACT);

                if (!methodSyntax.validateModifiers()) {
                    return unregister();
                }
                if (!product.registerMethod(method)) {
                    Skript.error("Method '%s' already exists in this class", method);
                    return unregister();
                }
                syntaxes.add(methodSyntax);
            }
        }

        return true;
    }

    @Override
    public boolean load() {
        ClassContextData data = ClassContextData.get();
        data.contextClass = product;

        for (ClassSyntax<?> syntax : syntaxes) {
            data.contextSyntax = syntax;
            if (!syntax.parseDefaults()) return unregister();
            if (syntax instanceof SecMethod method) method.loadTrigger();
        }
        ClassManager.revalidateStaticFields(product);
        data.clear(); syntaxes.clear();
        return true;
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "interface "+name;
    }
}

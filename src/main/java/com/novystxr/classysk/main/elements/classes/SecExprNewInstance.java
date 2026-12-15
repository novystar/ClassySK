package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.Skript;
import ch.njol.skript.config.Node;
import ch.njol.skript.config.SectionNode;
import ch.njol.skript.doc.*;
import ch.njol.skript.expressions.base.SectionExpression;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.util.Kleenean;
import ch.njol.util.coll.CollectionUtils;
import com.novystxr.classysk.Classysk;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.anonymous.AnonymousClass;
import com.novystxr.classysk.api.classes.*;
import com.novystxr.classysk.api.fields.FieldValidator;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.methods.SkriptMethod;
import com.novystxr.classysk.api.anonymous.AnonymousMethod;
import com.novystxr.classysk.api.util.ParserUtils;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.main.elements.methods.SecMethod;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.DefaultSyntaxInfos;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Name("New Instance")
@Keywords({"constructor", "create class", "creation"})
@Description("Create a new instance of a class, you can optionally supply fields as a section")
@Example("set {_myClass} to new instance of MyClass")
@Example("""
    set {_myClass} to new instance of PlayerStats:
    \tkills: 30
    \tbalance: 5000
    """)
@Since("1.0.0")
public class SecExprNewInstance extends SectionExpression<Object> implements ClassContextHolder {

    private static final Pattern VALID_NODE_PATTERN = Pattern.compile("("+ Classysk.NAME_PATTERN +"): (.+)");

    public static void register(SyntaxRegistry registry) {
        registry.register(
            SyntaxRegistry.EXPRESSION,
            DefaultSyntaxInfos.Expression.builder(SecExprNewInstance.class, Object.class)
                .addPattern("[a] new [instance of] <"+ Classysk.CLASSNAME_PATTERN +">")
                .supplier(SecExprNewInstance::new)
                .priority(SyntaxInfo.COMBINED)
                .build()
        );
    }
    private String name;
    private ClassIdentity contextClass;

    private SkriptClass targetClass;
    private final Map<String, Expression<?>> fields = new HashMap<>();

    private AnonymousClass anonymousClass;
    private List<SkriptMethod> abstractMethods;
    private final List<SecMethod> methods = new ArrayList<>();

    @Override
    public boolean init(Expression<?>[] expressions, int pattern, Kleenean delayed, ParseResult result, @Nullable SectionNode sectionNode, @Nullable List<TriggerItem> triggerItems) {
        name = StringUtils.getLowerCase(result.regexes.getFirst());

        contextClass = SkriptMethod.getContextClass(getParser());
        targetClass = ClassManager.getClass(name, SkriptClass.class);

        if (targetClass == null) {
            Skript.error("Class '%s' does not exist", StringUtils.titleCase(name));
            return false;
        }
        abstractMethods = targetClass.methodRegistry().getAbstract();

        if (sectionNode != null) {
            for (Node node : sectionNode) {
                String key = node.getKey();
                if (key == null) throw new IllegalStateException("Got node with null key");
                Matcher matcher = VALID_NODE_PATTERN.matcher(key);

                if (matcher.matches()) {
                    if (!parseField(node, matcher)) return false;
                } else {
                    if (anonymousClass == null)
                        anonymousClass = new AnonymousClass(name);
                    if (!parseMethod(node, key)) return false;
                }
            }
        }
        if (anonymousClass != null) {
            targetClass = anonymousClass;
        }
        methods.forEach(SecMethod::loadTrigger);
        methods.clear();
        if (!abstractMethods.isEmpty()) {
            Skript.error("%s abstract method(s) need to be implemented to create an instance of '%s'", abstractMethods.size(), targetClass.getEffectiveName());
            return false;
        }
        return true;
    }

    private boolean parseField(Node node, MatchResult matchResult) {
        String fieldName = StringUtils.getConfigLowerCase(matchResult.group(1));
        String unparsedValue = matchResult.group(2);

        SkriptField field = targetClass.getField(fieldName);
        if (field == null) {
            Skript.error("Could not find field '%s' from class: %s", fieldName, targetClass.getEffectiveName());
            return false;
        }
        FieldValidator validator = new FieldValidator(getErrorSource(), contextClass, fieldName, false, false);
        if (!validator.validate(field, contextClass)) return false;

        Expression<?> valueExpr = ParserUtils.parseExprNode(unparsedValue, node, field.type());
        if (valueExpr == null) return false;

        fields.put(fieldName, valueExpr);
        return true;
    }

    private boolean parseMethod(Node node, String nodeKey) {
        SecMethod secMethod = ParserUtils.parseNodeAsInfos(node, "Invalid entry: " + nodeKey, SecMethod.ANONYMOUS_INFO);
        if (secMethod == null) return false;

        SkriptMethod method = new AnonymousMethod(secMethod.forClass(anonymousClass));
        SkriptMethod target = targetClass.getExactMethod(method.identifier);

        if (!targetClass.hasModifier(Modifier.ABSTRACT)) {
            Skript.error("Only abstract classes can be implemented anonymously");
            return false;
        }
        if (target == null) {
            Skript.error("Anonymous methods must override an existing method");
            return false;
        }
        abstractMethods.remove(target);
        method.addModifiers(target.accessType(), Modifier.OVERRIDE);

        if (target.accessType() != method.accessType()) {
            Skript.error("Access type cannot be changed in an anonymous override.");
            return false;
        }
        if (!method.validateOverride(target)) {
            return false;
        }
        if (!anonymousClass.registerMethod(method)) {
            Skript.error("That method has already been implemented here");
            return false;
        }
        secMethod.method = method;
        methods.add(secMethod);
        return true;
    }

    @Override
    protected ClassInstance @Nullable [] get(Event event) {
        ClassInstance newInstance = targetClass.createInstance(event);

        for (Entry<String, Expression<?>> entry : fields.entrySet()) {
            String fieldName = entry.getKey();
            Expression<?> valueExpr = entry.getValue();

            Object[] value = valueExpr.getArray(event);
            String[] keys = null;
            if (valueExpr instanceof KeyProviderExpression<?> keyExpr && keyExpr.canReturnKeys() && keyExpr.areKeysRecommended()) {
                keys = keyExpr.getArrayKeys(event);
            }

            newInstance.setFieldValue(fieldName, value, keys);
        }
        return CollectionUtils.array(newInstance);
    }

    @Override
    public boolean isSingle() {
        return true;
    }

    @Override
    public Class<? extends ClassInstance> getReturnType() {
        return targetClass.getSubclass();
    }

    @Override
    public ClassIdentity getContextClass() {
        return targetClass;
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "new instance of "+StringUtils.titleCase(name);
    }
}

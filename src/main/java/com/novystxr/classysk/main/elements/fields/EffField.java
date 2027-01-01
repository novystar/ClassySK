package com.novystxr.classysk.main.elements.fields;

import ch.njol.skript.Skript;
import ch.njol.skript.lang.*;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import ch.njol.skript.util.ClassInfoReference;
import ch.njol.util.Kleenean;
import com.novystxr.classysk.Classysk;
import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassIdentity;
import com.novystxr.classysk.api.fields.SkriptField;
import com.novystxr.classysk.api.util.DefaultValue;
import com.novystxr.classysk.api.util.StringUtils;
import com.novystxr.classysk.api.util.ExprUtils;
import com.novystxr.classysk.main.elements.ClassSyntax;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.skriptlang.skript.registration.SyntaxInfo;
import org.skriptlang.skript.registration.SyntaxRegistry;

public class EffField extends Effect implements ClassSyntax<SkriptField> {

    public static void register(SyntaxRegistry registry) {
        //noinspection ThrowableInstanceNeverThrown
        Skript.exception(new IllegalStateException("EffField should not be registered"));

        registry.register(SyntaxRegistry.EFFECT, INFO);
    }

    public static SyntaxInfo<EffField> INTERFACE_INFO = SyntaxInfo.builder(EffField.class)
        .addPattern("[public] [static] [:const] <"+ Classysk.NAME_PATTERN +">\\: %*classinfo% [= <.+>]")
        .supplier(EffField::new)
        .build();

    public static SyntaxInfo<EffField> INFO = SyntaxInfo.builder(EffField.class)
        .addPattern("(:public|:protected|:private) [:static] [:const] <"+ Classysk.NAME_PATTERN +">\\: %*classinfo% [= <.+>]")
        .supplier(EffField::new)
        .build();


    public String name;
    public SkriptField field;

    @Override
    public boolean init(Expression<?>[] exprs, int pattern, Kleenean isDelayed, ParseResult result) {
        name = StringUtils.getConfigLowerCase(result.regexes.getFirst());
        ClassInfoReference reference = ExprUtils.getClassRef(exprs[0]);

        boolean isPlural = reference.isPlural().isTrue();
        Class<?> type = reference.getClassInfo().getC();

        DefaultValue<?> defaultValue = null;
        if (result.regexes.size() == 2) {
            String rawExpr = result.regexes.get(1).group().trim();
            defaultValue = new DefaultValue.Dynamic<>(rawExpr, type, isPlural);
        }
        this.field = new SkriptField(name, type, Modifier.collect(result.tags), isPlural, defaultValue);
        return true;
    }

    @Override
    public SkriptField getProduct() {
        return field;
    }

    @Override
    public SkriptField getProductForClass(ClassIdentity clazz) {
        field.origin = clazz.getName();
        return field;
    }

    @Override
    public boolean parseDefaults() {
        if (field.defaultValue != null) {
            return field.defaultValue.parse(getNode());
        }
        return true;
    }

    @Override
    protected void execute(Event event) {
        throw new IllegalStateException();
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "field declaration";
    }
}

package com.novystxr.classysk.main.elements;

import ch.njol.skript.classes.ClassInfo;
import ch.njol.skript.classes.Parser;
import ch.njol.skript.classes.Serializer;
import ch.njol.skript.lang.ParseContext;
import ch.njol.skript.registrations.Classes;
import ch.njol.yggdrasil.Fields;
import ch.njol.yggdrasil.Fields.FieldContext;
import com.novystxr.classysk.api.assignability.AssignabilityBridge;
import com.novystxr.classysk.api.assignability.TypedInstanceWrapper;
import com.novystxr.classysk.api.classes.*;
import com.novystxr.classysk.api.fields.SerializableField;
import com.novystxr.classysk.api.util.StringUtils;
import org.skriptlang.skript.addon.SkriptAddon;
import org.skriptlang.skript.lang.comparator.Comparators;
import org.skriptlang.skript.lang.comparator.Relation;
import org.skriptlang.skript.lang.properties.Property;
import org.skriptlang.skript.lang.properties.handlers.base.ExpressionPropertyHandler;

import java.io.StreamCorruptedException;

@SuppressWarnings("UnstableApiUsage")
public class Types {
    public static Parser<ClassInstance> classParser = new Parser<>() {

        @Override
        public boolean canParse(ParseContext context) {
            return false;
        }

        @Override
        public String toString(ClassInstance instance, int flags) {
            return instance.getEffectiveName() + " instance";
        }

        @Override
        public String toVariableNameString(ClassInstance instance) {
            return instance.getEffectiveName() + " instance" + " (" + instance.hashCode() + ")";
        }
    };

    public static void register(SkriptAddon addon) {

        Classes.registerClass(new ClassInfo<>(ClassReference.class, "classreference")
            .since("1.0.0")
            .user("class reference(s)?")
            .name("Class Reference")
            .property(Property.NAME, "The name of the class", addon,
                ExpressionPropertyHandler.of(ClassReference::name, String.class))
            .description("Non-instance reference of a class, represents the class as a whole")
            .parser(new Parser<>() {

                @Override
                public boolean canParse(ParseContext context) {
                    return false;
                }

                @Override
                public String toString(ClassReference o, int flags) {
                    return "Class " + StringUtils.titleCase(o.name());
                }

                @Override
                public String toVariableNameString(ClassReference o) {
                    return "Class " + o.name();
                }
            })
        );

        Classes.registerClass(new ClassInfo<>(ClassInstance.class, "classinstance")
            .since("1.0.0, 1.2.0 (Concrete Types)")
            .user("instances?")
            .usage("[%-class%] instance[s]")
            .examples(
                "function getPlayerManager() :: PlayerManager instance:",
                "function getAnyClassInstance() :: instance:"
            )
            .name("Class Instance")
            .property(Property.NAME, "The name of the class this instance belongs to", addon,
                ExpressionPropertyHandler.of(ClassInstance::getName, String.class))
            .description("Instance version of a class, holds non-static methods and fields, representing a created instance of a class.")
            .parser(classParser)
            .serializer(new Serializer<>() {
                @Override
                public Fields serialize(ClassInstance instance) {
                    Fields fields = new Fields();
                    fields.putObject("name", instance.getName());

                    for (var entry : instance.fieldValues().entrySet()) {
                        String fieldName = entry.getKey();
                        Object[] value = entry.getValue();
                        SerializableField sField = new SerializableField(value, instance.fieldKeys().get(fieldName));

                        if (sField.canBeSaved()) {
                            fields.putObject("field:" + fieldName, sField);
                        }
                    }
                    return fields;
                }

                @Override
                protected ClassInstance deserialize(Fields fields) throws StreamCorruptedException {
                    String name = fields.getAndRemoveObject("name", String.class);
                    name = StringUtils.getLowerCase(name);

                    ClassInstance instance = ClassInstance.newInstance(name);
                    for (FieldContext context : fields) {
                        if (!context.getID().startsWith("field:")) continue;

                        String fieldName = context.getID().substring("field:".length());
                        SerializableField sField = context.getObject(SerializableField.class);
                        if (sField == null) throw new StreamCorruptedException();

                        instance.fieldValues().put(fieldName, sField.value);
                        if (sField.keys != null) {
                            instance.fieldKeys().put(fieldName, sField.keys);
                        }
                    }
                    return instance;
                }

                @Override
                public boolean mustSyncDeserialization() {
                    return true;
                }

                @Override
                protected boolean canBeInstantiated() {
                    return false;
                }
            })
        );
        Comparators.registerComparator(TypedInstanceWrapper.class, ClassInstance.class,
            (wrapped, unwrapped) -> Relation.get(wrapped.unwrap() == unwrapped));

        Classes.registerClass(new ClassInfo<>(AssignabilityBridge.class, "typedinstance")
            .serializeAs(ClassInstance.class)
            .parser(new Parser<>() {
                @Override
                public boolean canParse(ParseContext context) {
                    return classParser.canParse(context);
                }
                @Override
                public String toString(AssignabilityBridge o, int flags) {
                    return classParser.toString(o.unwrap(), flags);
                }
                @Override
                public String toVariableNameString(AssignabilityBridge o) {
                    return classParser.toVariableNameString(o.unwrap());
                }
            })
        );

    }
}

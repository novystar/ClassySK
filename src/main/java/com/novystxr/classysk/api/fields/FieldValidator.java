package com.novystxr.classysk.api.fields;

import ch.njol.skript.Skript;
import com.novystxr.classysk.api.Validator;
import com.novystxr.classysk.api.classes.ClassInstance;
import com.novystxr.classysk.api.classes.ClassIdentity;
import org.jspecify.annotations.Nullable;
import org.skriptlang.skript.log.runtime.ErrorSource;

import static com.novystxr.classysk.api.Modifier.PRIVATE;
import static com.novystxr.classysk.api.Modifier.PROTECTED;

public class FieldValidator extends Validator<SkriptField> {

    private final String fieldName;
    private final boolean isStatic;
    private final boolean isCall;

    public FieldValidator(ErrorSource errorSource, ClassIdentity contextClass, String fieldName, boolean isStatic, boolean isCall) {
        super(errorSource, contextClass);
        this.fieldName = fieldName;
        this.isStatic = isStatic;
        this.isCall = isCall;
    }

    @Override
    public boolean validate(SkriptField field, ClassIdentity contextClass) {
        ClassIdentity origin = field.getOrigin();
        if (field.hasModifier(PRIVATE) && contextClass != origin) {
            Skript.error("Private fields can only be accessed from within their own class");
            return false;
        }
        if (isCall && field.hasModifier(PROTECTED) && (contextClass == null || !contextClass.inherits(origin))) {
            Skript.error("Protected fields can only be accessed from inheritors");
            return false;
        }
        if (field.isStatic() && !isStatic) {
            Skript.error("Static fields do not belong to any instance");
            return false;
        }
        if (!field.isStatic() && isStatic) {
            Skript.error("This field is only accessible from instances");
            return false;
        }
        return true;
    }

    @Override
    protected @Nullable SkriptField getProductFromInstance(ClassInstance instance) {
        SkriptField field = instance.getField(fieldName);
        if (field == null) Skript.error("Could not resolve field '%s' from %s", fieldName, instance.getEffectiveName());
        return field;
    }

    protected @Nullable SkriptField getProductFromClass(ClassIdentity clazz) {
        SkriptField field = clazz.getField(fieldName);
        if (field == null) Skript.error("Could not resolve field '%s'", fieldName);
        return field;
    }
}

package com.novystxr.classysk.main;

import com.novystxr.classysk.Classysk;
import com.novystxr.classysk.main.elements.*;
import com.novystxr.classysk.main.elements.classes.*;
import com.novystxr.classysk.main.elements.fields.*;
import com.novystxr.classysk.main.elements.methods.*;
import org.skriptlang.skript.addon.AddonModule;
import org.skriptlang.skript.addon.SkriptAddon;

public class MainModule implements AddonModule {

    @Override
    public void load(SkriptAddon addon) {
        Types.register(addon);

        register(addon,
            CondInstanceOf::register,

            EffMethodCall::register,

            ExprClass::register,
            ExprFieldAccess::register,
            ExprMethodCall::register,
            ExprSelf::register,

            PropExprClass::register,

            SecExprNewInstance::register,

            StructClass::register,
            StructInterface::register
        );

        if (Classysk.TYPES_ALLOWED)
            register(addon, ExprCast::register);

        //register(addon, SecMethod::register, EffField::register); // docs only
    }

    @Override
    public String name() {
        return "Main";
    }

}

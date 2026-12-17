package com.novystxr.classysk.api.anonymous;


import com.novystxr.classysk.api.Modifier;
import com.novystxr.classysk.api.classes.ClassManager;
import com.novystxr.classysk.api.classes.SkriptClass;
import com.novystxr.classysk.api.classes.SkriptInterface;
import org.bukkit.event.Event;

public class AnonymousClass extends SkriptClass {

    public AnonymousClass(String name) {
        super(name, Modifier.none(),
            ClassManager.classExists(name, SkriptClass.class) ? name : null,
            ClassManager.classExists(name, SkriptInterface.class) ? new String[]{ name } : new String[0]);
    }

    @Override
    public AnonymousInstance createInstance(Event event) {
        AnonymousInstance instance = AnonymousInstance.newInstance(name, this, event);
        instance.setDefaults();
        return instance;
    }

    @Override
    public Class<? extends AnonymousInstance> getSubclass() {
        return AnonymousInstance.getSubclass(name);
    }

    @Override
    public SkriptClass refresh() {
        return this;
    }
}

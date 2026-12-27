package com.novystxr.classysk.api.classes;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

public class ClassContextEvent extends Event {
    public final ClassInstance instance;

    public ClassContextEvent(ClassInstance instance) {
        this.instance = instance;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        throw new IllegalStateException("This should not be called");
    }
}

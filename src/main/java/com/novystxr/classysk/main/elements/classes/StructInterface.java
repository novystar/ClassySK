package com.novystxr.classysk.main.elements.classes;

import ch.njol.skript.lang.Literal;
import ch.njol.skript.lang.SkriptParser.ParseResult;
import org.bukkit.event.Event;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnknownNullability;
import org.skriptlang.skript.lang.entry.EntryContainer;
import org.skriptlang.skript.lang.structure.Structure;

public class StructInterface extends Structure {
    @Override
    public boolean init(Literal<?>[] args, int matchedPattern, ParseResult parseResult, @UnknownNullability EntryContainer entryContainer) {
        return false;
    }

    @Override
    public boolean load() {
        return false;
    }

    @Override
    public String toString(@Nullable Event event, boolean debug) {
        return "interface";
    }
}

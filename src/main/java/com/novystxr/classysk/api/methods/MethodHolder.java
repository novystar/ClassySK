package com.novystxr.classysk.api.methods;

import com.novystxr.classysk.api.methods.MethodParser.ParsedMethodReference;
import com.novystxr.classysk.api.methods.MethodRegistry.MethodIdentifier;

import java.util.Collection;

public interface MethodHolder {

    MethodRegistry methodRegistry();

    default SkriptMethod getExactMethod(MethodIdentifier identifier) {
        return methodRegistry().getExactMethod(identifier);
    }
    default SkriptMethod[] getCandidates(ParsedMethodReference reference) {
        return methodRegistry().getOverloadCandidates(reference).toArray(SkriptMethod[]::new);
    }

    default Collection<SkriptMethod> getAbstractMethods() {
        return methodRegistry().getAbstract();
    }

    default boolean registerMethod(SkriptMethod method) {
        return methodRegistry().registerMethod(method);
    }

}

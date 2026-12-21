package com.novystxr.classysk.api.methods;

import com.novystxr.classysk.api.methods.MethodParser.ParsedMethodReference;
import com.novystxr.classysk.api.methods.MethodRegistry.MethodIdentifier;

import java.util.Collection;

public interface MethodHolder {

    MethodRegistry methodRegistry();

    Collection<SkriptMethod> getMethodsToImplement(int skip);

    default SkriptMethod getExactMethod(MethodIdentifier identifier, int skip) {
        if (skip != 0) return null;
        return methodRegistry().getExactMethod(identifier);
    }

    default SkriptMethod getExactMethod(MethodIdentifier identifier) {
        return getExactMethod(identifier, 0);
    }


    default SkriptMethod[] getCandidates(ParsedMethodReference reference, int skip) {
        if (skip != 0) return new SkriptMethod[0];
        return methodRegistry().getOverloadCandidates(reference).toArray(SkriptMethod[]::new);
    }

    default SkriptMethod[] getCandidates(ParsedMethodReference reference) {
        return getCandidates(reference, 0);
    }


    default boolean registerMethod(SkriptMethod method) {
        return methodRegistry().registerMethod(method);
    }

}

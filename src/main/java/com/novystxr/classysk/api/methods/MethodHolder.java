package com.novystxr.classysk.api.methods;

import com.novystxr.classysk.api.methods.MethodParser.ParsedMethodReference;
import com.novystxr.classysk.api.methods.MethodRegistry.MethodIdentifier;

public interface MethodHolder {

    SkriptMethod getExactMethod(MethodIdentifier identifier);
    SkriptMethod[] getCandidates(ParsedMethodReference reference);

}

package com.novystxr.classysk.api.methods;

import com.novystxr.classysk.api.classes.ClassInstance;
import com.novystxr.classysk.api.classes.ClassContextEvent;

public class MethodEvent extends ClassContextEvent {

    public Object[] returnValues;
    public String[] returnKeys;

    public MethodEvent(ClassInstance instance) {
        super(instance);
    }
}

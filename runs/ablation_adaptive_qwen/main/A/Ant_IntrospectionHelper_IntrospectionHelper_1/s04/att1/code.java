*
     * @see #getHelper(Class)
     */
private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    
    for (int i = 0; i < methods.length; i++) {
        final Method m = methods[i];
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();
        
        if (isAddTypeMethod(m, name, returnType, args)) {
            insertAddTypeMethod(m);
        } else if (shouldSkipMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
            addTextMethod = m;
        } else if (isSetterMethod(name, returnType, args)) {
            processSetterMethod(m, name, args);
        } else if (isCreateMethod(name, returnType, args)) {
            processCreateMethod(m, name, returnType);
        } else if (isAddConfiguredMethod(m, name, returnType, args)) {
            processAddConfiguredMethod(m, name, args);
        } else if (isAddMethod(m, name, returnType, args)) {
            processAddMethod(m, name, args);
        }
    }
    addText = addTextMethod;
}

private boolean isAddTypeMethod(Method m, String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean shouldSkipMethod(String name, Class[] args) {
    return (org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
                && args.length == 1 && isHiddenSetMethod(name, args[0]))
            || (isContainer() && args.length == 1 && "addTask".equals(name)
                && org.apache.tools.ant.Task.class.equals(args[0]));
}

private boolean isAddTextMethod(String name, Class returnType, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isSetterMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray();
}

private void processSetterMethod(Method m, String name, Class[] args) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    
    if (as != null) {
        if (shouldIgnoreSetterOverride(as, args)) {
            return;
        }
    }
    
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private boolean shouldIgnoreSetterOverride(AttributeSetter as, Class[] args) {
    return java.lang.String.class.equals(args[0])
            || (java.io.File.class.equals(args[0]) 
                && (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)));
}

private boolean isCreateMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0;
}

private void processCreateMethod(Method m, String name, Class returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private boolean isAddConfiguredMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void processAddConfiguredMethod(Method m, String name, Class[] args) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
            constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private boolean isAddMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("add")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void processAddMethod(Method m, String name, Class[] args) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "add");
        if (nestedTypes.get(propName) != null) {
            return; // addConfigured takes precedence
        }
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
                constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructor(Class argClass) throws NoSuchMethodException {
    try {
        return argClass.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return argClass.getConstructor(new Class[] {Project.class});
    }
}
private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    
    for (int i = 0; i < methods.length; i++) {
        final Method m = methods[i];
        processMethod(m, &addTextMethod);
    }
    addText = addTextMethod;
}

private void processMethod(Method m, Method[] addTextMethodRef) {
    final String name = m.getName();
    Class returnType = m.getReturnType();
    Class[] args = m.getParameterTypes();
    Method addTextMethod = addTextMethodRef[0];

    // Check add[Configured](Class) pattern
    if (isAddTypeMethod(m, name, returnType, args)) {
        insertAddTypeMethod(m);
        return;
    }
    
    // Skip hidden set methods for ProjectComponent
    if (shouldSkipHiddenSetMethod(args, name)) {
        return;
    }
    
    // Skip addTask for TaskContainers
    if (shouldSkipAddTask(name, args)) {
        return;
    }
    
    // Handle addText method
    if (isAddTextMethod(name, returnType, args)) {
        addTextMethodRef[0] = m;
    } else if (isSetterMethod(name, returnType, args)) {
        handleSetterMethod(m, name, args);
    } else if (isCreateMethod(name, returnType, args)) {
        handleCreateMethod(m, name, returnType);
    } else if (isAddConfiguredMethod(name, returnType, args)) {
        handleAddConfiguredMethod(m, args);
    } else if (isAddMethod(name, returnType, args)) {
        handleAddMethod(m, args);
    }
}

private boolean isAddTypeMethod(Method m, String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean shouldSkipHiddenSetMethod(Class[] args, String name) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean shouldSkipAddTask(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isAddTextMethod(String name, Class returnType, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isSetterMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray();
}

private void handleSetterMethod(Method m, String name, Class[] args) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    
    if (as != null && shouldSkipSetterOverride(as, args)) {
        return;
    }
    
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private boolean shouldSkipSetterOverride(AttributeSetter as, Class[] args) {
    if (java.lang.String.class.equals(args[0])) {
        return true; // Skip string version when non-string exists
    }
    if (java.io.File.class.equals(args[0])) {
        return Resource.class.equals(as.type) || FileProvider.class.equals(as.type);
    }
    return false;
}

private boolean isCreateMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0;
}

private void handleCreateMethod(Method m, String name, Class returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private boolean isAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void handleAddConfiguredMethod(Method m, Class[] args) {
    try {
        Constructor constructor = getConstructorForArg(args[0]);
        String propName = getPropertyName(m.getName(), "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
            constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private boolean isAddMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("add")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void handleAddMethod(Method m, Class[] args) {
    try {
        String propName = getPropertyName(m.getName(), "add");
        if (nestedTypes.get(propName) != null) {
            return; // addConfigured takes precedence
        }
        
        Constructor constructor = getConstructorForArg(args[0]);
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
                constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructorForArg(Class argClass) throws NoSuchMethodException {
    try {
        return argClass.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return argClass.getConstructor(new Class[] {Project.class});
    }
}
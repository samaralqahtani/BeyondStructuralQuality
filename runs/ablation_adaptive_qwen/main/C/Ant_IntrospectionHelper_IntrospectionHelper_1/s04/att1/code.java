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
            continue;
        }
        
        if (shouldSkipHiddenMethod(name, args)) {
            continue;
        }
        
        if (isAddTextMethod(m, name, returnType, args)) {
            addTextMethod = m;
        } else if (isSetterMethod(m, name, returnType, args)) {
            processSetterMethod(m, args, name);
        } else if (isCreateMethod(m, name, returnType, args)) {
            processCreateMethod(m, returnType, name);
        } else if (isAddConfiguredMethod(m, name, returnType, args)) {
            processAddConfiguredMethod(m, args, name);
        } else if (isAddMethod(m, name, returnType, args)) {
            processAddMethod(m, args, name);
        }
    }
    addText = addTextMethod;
}

private boolean isAddTypeMethod(Method m, String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean shouldSkipHiddenMethod(String name, Class[] args) {
    if (org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && args.length == 1 && isHiddenSetMethod(name, args[0])) {
        return true;
    }
    
    if (isContainer() && args.length == 1 && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(args[0])) {
        return true;
    }
    
    return false;
}

private boolean isAddTextMethod(Method m, String name, Class returnType, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isSetterMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray();
}

private boolean isCreateMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0;
}

private boolean isAddConfiguredMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private boolean isAddMethod(Method m, String name, Class returnType, Class[] args) {
    return name.startsWith("add")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void processSetterMethod(Method m, Class[] args, String name) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    
    if (as != null) {
        if (shouldSkipSetterOverride(as, args)) {
            return;
        }
    }
    
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private boolean shouldSkipSetterOverride(AttributeSetter as, Class[] args) {
    if (java.lang.String.class.equals(args[0])) {
        return true;
    }
    
    if (java.io.File.class.equals(args[0])) {
        if (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)) {
            return true;
        }
    }
    
    return false;
}

private void processCreateMethod(Method m, Class returnType, String name) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private void processAddConfiguredMethod(Method m, Class[] args, String name) {
    try {
        Constructor constructor = getConstructorForAddConfigured(args[0]);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
            constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private void processAddMethod(Method m, Class[] args, String name) {
    try {
        Constructor constructor = getConstructorForAdd(args[0]);
        String propName = getPropertyName(name, "add");
        
        if (nestedTypes.get(propName) != null) {
            return;
        }
        
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
                constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructorForAddConfigured(Class argClass) throws NoSuchMethodException {
    try {
        return argClass.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return argClass.getConstructor(new Class[] {Project.class});
    }
}

private Constructor getConstructorForAdd(Class argClass) throws NoSuchMethodException {
    try {
        return argClass.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return argClass.getConstructor(new Class[] {Project.class});
    }
}
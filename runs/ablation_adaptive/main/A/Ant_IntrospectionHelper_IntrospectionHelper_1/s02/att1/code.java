private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (Method method : methods) {
        processMethod(method);
    }

    addText = addTextMethod;
}

private void processMethod(Method method) {
    final String name = method.getName();
    Class returnType = method.getReturnType();
    Class[] args = method.getParameterTypes();

    if (isAddConfiguredPattern(name, returnType, args)) {
        insertAddTypeMethod(method);
    } else if (isHiddenSetMethod(name, args)) {
        // continue
    } else if (isAddTask(name, args)) {
        // continue
    } else if (isAddText(name, returnType, args)) {
        addTextMethod = method;
    } else if (isSetMethod(name, returnType, args)) {
        processSetMethod(method, args);
    } else if (isCreateMethod(name, returnType, args)) {
        processCreateMethod(method, returnType);
    } else if (isAddConfiguredMethod(name, returnType, args)) {
        processAddConfiguredMethod(method, args);
    } else if (isAddMethod(name, returnType, args)) {
        processAddMethod(method, args);
    }
}

private boolean isAddConfiguredPattern(String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethod(String name, Class[] args) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean isAddTask(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isAddText(String name, Class returnType, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isSetMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray();
}

private boolean isCreateMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0;
}

private boolean isAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private boolean isAddMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("add")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void processSetMethod(Method method, Class[] args) {
    String propName = getPropertyName(method.getName(), "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    if (as != null) {
        if (java.lang.String.class.equals(args[0])) {
            return;
        }
        if (java.io.File.class.equals(args[0])) {
            if (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)) {
                return;
            }
        }
    }
    as = createAttributeSetter(method, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private void processCreateMethod(Method method, Class returnType) {
    String propName = getPropertyName(method.getName(), "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(method));
    }
}

private void processAddConfiguredMethod(Method method, Class[] args) {
    try {
        Constructor constructor = getConstructor(args);
        String propName = getPropertyName(method.getName(), "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private void processAddMethod(Method method, Class[] args) {
    try {
        Constructor constructor = getConstructor(args);
        String propName = getPropertyName(method.getName(), "add");
        if (nestedTypes.get(propName) != null) {
            return;
        }
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructor(Class[] args) throws NoSuchMethodException {
    Constructor constructor;
    try {
        constructor = args[0].getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        constructor = args[0].getConstructor(new Class[] {Project.class});
    }
    return constructor;
}
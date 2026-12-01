private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (Method m : methods) {
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();
        if (isAddConfiguredMethod(name, returnType, args)) {
            insertAddTypeMethod(m);
        } else if (isHiddenSetMethod(name, args)) {
            continue;
        } else if (isAddTaskMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
            addTextMethod = m;
        } else if (isSetMethod(name, returnType, args)) {
            handleSetMethod(m, args);
        } else if (isCreateMethod(name, returnType, args)) {
            handleCreateMethod(m, returnType);
        } else if (isAddConfiguredMethod(name, returnType, args)) {
            handleAddConfiguredMethod(m, args);
        } else if (isAddMethod(name, returnType, args)) {
            handleAddMethod(m, args);
        }
    }
    addText = addTextMethod;
}

private boolean isAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethod(String name, Class[] args) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean isAddTaskMethod(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isAddTextMethod(String name, Class returnType, Class[] args) {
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

private void handleSetMethod(Method m, Class[] args) {
    String propName = getPropertyName(m.getName(), "set");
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
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private void handleCreateMethod(Method m, Class returnType) {
    String propName = getPropertyName(m.getName(), "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private void handleAddConfiguredMethod(Method m, Class[] args) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(m.getName(), "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private void handleAddMethod(Method m, Class[] args) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(m.getName(), "add");
        if (nestedTypes.get(propName) != null) {
            return;
        }
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m, constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructor(Class arg) throws NoSuchMethodException {
    try {
        return arg.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return arg.getConstructor(new Class[] {Project.class});
    }
}
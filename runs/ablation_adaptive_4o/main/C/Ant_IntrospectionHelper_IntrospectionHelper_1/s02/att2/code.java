private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (int i = 0; i < methods.length; i++) {
        Method method = methods[i];
        String name = method.getName();
        Class returnType = method.getReturnType();
        Class[] args = method.getParameterTypes();

        if (isAddOrAddConfiguredMethod(name, returnType, args)) {
            insertAddTypeMethod(method);
        } else if (isHiddenSetMethodForProjectComponent(name, args)) {
            continue;
        } else if (isHiddenAddTaskMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
            addTextMethod = method;
        } else if (isSetMethod(name, returnType, args)) {
            handleSetMethod(method, args, name);
        } else if (isCreateMethod(name, returnType, args)) {
            handleCreateMethod(method, name, returnType);
        } else if (isAddConfiguredMethod(name, returnType, args)) {
            handleAddConfiguredMethod(method, args, name);
        } else if (isAddMethod(name, returnType, args)) {
            handleAddMethod(method, args, name);
        }
    }
    addText = addTextMethod;
}

private boolean isAddOrAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return args.length == 1 && Void.TYPE.equals(returnType) &&
            ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethodForProjectComponent(String name, Class[] args) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean) &&
            args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean isHiddenAddTaskMethod(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name) &&
            org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isAddTextMethod(String name, Class returnType, Class[] args) {
    return "addText".equals(name) && Void.TYPE.equals(returnType) &&
            args.length == 1 && String.class.equals(args[0]);
}

private boolean isSetMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("set") && Void.TYPE.equals(returnType) &&
            args.length == 1 && !args[0].isArray();
}

private boolean isCreateMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray() &&
            !returnType.isPrimitive() && args.length == 0;
}

private boolean isAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured") && Void.TYPE.equals(returnType) &&
            args.length == 1 && isValidNestedType(args[0]);
}

private boolean isAddMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("add") && Void.TYPE.equals(returnType) &&
            args.length == 1 && isValidNestedType(args[0]);
}

private boolean isValidNestedType(Class arg) {
    return !String.class.equals(arg) && !arg.isArray() && !arg.isPrimitive();
}

private void handleSetMethod(Method method, Class[] args, String name) {
    String propName = getPropertyName(name, "set");
    AttributeSetter existingSetter = (AttributeSetter) attributeSetters.get(propName);

    if (existingSetter != null && shouldIgnoreSetMethod(existingSetter, args[0])) {
        return;
    }

    AttributeSetter newSetter = createAttributeSetter(method, args[0], propName);
    if (newSetter != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, newSetter);
    }
}

private boolean shouldIgnoreSetMethod(AttributeSetter existingSetter, Class argType) {
    return String.class.equals(argType) ||
            (java.io.File.class.equals(argType) &&
                    (org.apache.tools.ant.types.Resource.class.equals(existingSetter.type) ||
                            org.apache.tools.ant.types.resources.FileProvider.class.equals(existingSetter.type)));
}

private void handleCreateMethod(Method method, String name, Class returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(method));
    }
}

private void handleAddConfiguredMethod(Method method, Class[] args, String name) {
    try {
        Constructor constructor = findConstructor(args[0]);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException ignored) {
        // Ignore if no valid constructor is found
    }
}

private void handleAddMethod(Method method, Class[] args, String name) {
    try {
        Constructor constructor = findConstructor(args[0]);
        String propName = getPropertyName(name, "add");
        if (nestedTypes.get(propName) == null) {
            nestedTypes.put(propName, args[0]);
            nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD));
        }
    } catch (NoSuchMethodException ignored) {
        // Ignore if no valid constructor is found
    }
}

private Constructor findConstructor(Class clazz) throws NoSuchMethodException {
    try {
        return clazz.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return clazz.getConstructor(new Class[] {org.apache.tools.ant.Project.class});
    }
}
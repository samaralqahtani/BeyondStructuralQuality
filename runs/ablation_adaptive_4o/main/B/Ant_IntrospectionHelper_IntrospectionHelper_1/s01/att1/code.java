private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (Method method : methods) {
        String name = method.getName();
        Class<?> returnType = method.getReturnType();
        Class<?>[] args = method.getParameterTypes();

        if (isAddTypeMethod(name, returnType, args)) {
            insertAddTypeMethod(method);
        } else if (isHiddenSetMethodForProjectComponent(bean, name, args)) {
            continue;
        } else if (isHiddenAddTaskMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
            addTextMethod = method;
        } else if (isSetMethod(name, returnType, args)) {
            handleSetMethod(method, args[0], name);
        } else if (isCreateMethod(name, returnType, args)) {
            handleCreateMethod(method, name, returnType);
        } else if (isAddConfiguredMethod(name, returnType, args)) {
            handleAddConfiguredMethod(method, args[0], name);
        } else if (isAddMethod(name, returnType, args)) {
            handleAddMethod(method, args[0], name);
        }
    }

    addText = addTextMethod;
}

private boolean isAddTypeMethod(String name, Class<?> returnType, Class<?>[] args) {
    return args.length == 1 && Void.TYPE.equals(returnType) &&
           ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethodForProjectComponent(Class<?> bean, String name, Class<?>[] args) {
    return ProjectComponent.class.isAssignableFrom(bean) &&
           args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean isHiddenAddTaskMethod(String name, Class<?>[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name) &&
           Task.class.equals(args[0]);
}

private boolean isAddTextMethod(String name, Class<?> returnType, Class<?>[] args) {
    return "addText".equals(name) && Void.TYPE.equals(returnType) &&
           args.length == 1 && String.class.equals(args[0]);
}

private boolean isSetMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("set") && Void.TYPE.equals(returnType) &&
           args.length == 1 && !args[0].isArray();
}

private boolean isCreateMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("create") && !returnType.isArray() &&
           !returnType.isPrimitive() && args.length == 0;
}

private boolean isAddConfiguredMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("addConfigured") && Void.TYPE.equals(returnType) &&
           args.length == 1 && isValidNestedType(args[0]);
}

private boolean isAddMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("add") && Void.TYPE.equals(returnType) &&
           args.length == 1 && isValidNestedType(args[0]);
}

private boolean isValidNestedType(Class<?> arg) {
    return !String.class.equals(arg) && !arg.isArray() && !arg.isPrimitive();
}

private void handleSetMethod(Method method, Class<?> argType, String name) {
    String propName = getPropertyName(name, "set");
    AttributeSetter existingSetter = (AttributeSetter) attributeSetters.get(propName);

    if (existingSetter != null && shouldIgnoreSetMethod(argType, existingSetter.type)) {
        return;
    }

    AttributeSetter newSetter = createAttributeSetter(method, argType, propName);
    if (newSetter != null) {
        attributeTypes.put(propName, argType);
        attributeSetters.put(propName, newSetter);
    }
}

private boolean shouldIgnoreSetMethod(Class<?> argType, Class<?> existingType) {
    if (String.class.equals(argType)) {
        return true;
    }
    if (File.class.equals(argType)) {
        return Resource.class.equals(existingType) || FileProvider.class.equals(existingType);
    }
    return false;
}

private void handleCreateMethod(Method method, String name, Class<?> returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(method));
    }
}

private void handleAddConfiguredMethod(Method method, Class<?> argType, String name) {
    try {
        Constructor<?> constructor = getConstructor(argType);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, argType);
        nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException ignored) {
        // Ignore methods without a valid constructor
    }
}

private void handleAddMethod(Method method, Class<?> argType, String name) {
    try {
        Constructor<?> constructor = getConstructor(argType);
        String propName = getPropertyName(name, "add");
        if (nestedTypes.get(propName) == null) {
            nestedTypes.put(propName, argType);
            nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD));
        }
    } catch (NoSuchMethodException ignored) {
        // Ignore methods without a valid constructor
    }
}

private Constructor<?> getConstructor(Class<?> argType) throws NoSuchMethodException {
    try {
        return argType.getConstructor();
    } catch (NoSuchMethodException ex) {
        return argType.getConstructor(Project.class);
    }
}
private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (Method method : methods) {
        String name = method.getName();
        Class<?> returnType = method.getReturnType();
        Class<?>[] args = method.getParameterTypes();

        if (isAddOrAddConfiguredMethod(name, returnType, args)) {
            insertAddTypeMethod(method);
        } else if (isHiddenSetMethodForProjectComponent(bean, name, args)) {
            continue;
        } else if (isHiddenAddTaskMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
            addTextMethod = method;
        } else if (isSetMethod(name, returnType, args)) {
            handleSetMethod(method, name, args);
        } else if (isCreateMethod(name, returnType, args)) {
            handleCreateMethod(method, name, returnType);
        } else if (isAddConfiguredMethod(name, returnType, args)) {
            handleAddConfiguredMethod(method, name, args);
        } else if (isAddMethod(name, returnType, args)) {
            handleAddMethod(method, name, args);
        }
    }

    addText = addTextMethod;
}

private boolean isAddOrAddConfiguredMethod(String name, Class<?> returnType, Class<?>[] args) {
    return args.length == 1 && Void.TYPE.equals(returnType) &&
            ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethodForProjectComponent(Class bean, String name, Class<?>[] args) {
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

private void handleSetMethod(Method method, String name, Class<?>[] args) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);

    if (as != null && shouldSkipSetMethod(as, args[0])) {
        return;
    }

    as = createAttributeSetter(method, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private boolean shouldSkipSetMethod(AttributeSetter as, Class<?> argType) {
    return String.class.equals(argType) ||
            (File.class.equals(argType) &&
                    (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)));
}

private boolean isCreateMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("create") && !returnType.isArray() &&
            !returnType.isPrimitive() && args.length == 0;
}

private void handleCreateMethod(Method method, String name, Class<?> returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(method));
    }
}

private boolean isAddConfiguredMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("addConfigured") && Void.TYPE.equals(returnType) &&
            args.length == 1 && isNonStringNonArrayNonPrimitive(args[0]);
}

private void handleAddConfiguredMethod(Method method, String name, Class<?>[] args) {
    try {
        Constructor<?> constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException ignored) {
    }
}

private boolean isAddMethod(String name, Class<?> returnType, Class<?>[] args) {
    return name.startsWith("add") && Void.TYPE.equals(returnType) &&
            args.length == 1 && isNonStringNonArrayNonPrimitive(args[0]);
}

private void handleAddMethod(Method method, String name, Class<?>[] args) {
    try {
        Constructor<?> constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "add");
        if (nestedTypes.get(propName) == null) {
            nestedTypes.put(propName, args[0]);
            nestedCreators.put(propName, new AddNestedCreator(method, constructor, AddNestedCreator.ADD));
        }
    } catch (NoSuchMethodException ignored) {
    }
}

private boolean isNonStringNonArrayNonPrimitive(Class<?> type) {
    return !String.class.equals(type) && !type.isArray() && !type.isPrimitive();
}

private Constructor<?> getConstructor(Class<?> clazz) throws NoSuchMethodException {
    try {
        return clazz.getConstructor();
    } catch (NoSuchMethodException ex) {
        return clazz.getConstructor(Project.class);
    }
}
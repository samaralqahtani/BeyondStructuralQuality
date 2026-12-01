private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (int i = 0; i < methods.length; i++) {
        Method method = methods[i];

        if (registerAddTypeMethod(method) || isHiddenMethod(method)) {
            continue;
        }

        if (isAddTextMethod(method)) {
            addTextMethod = method;
        } else if (isAttributeSetter(method)) {
            registerAttributeSetter(method);
        } else if (isNestedCreator(method)) {
            registerNestedCreator(method);
        } else if (isAddConfiguredMethod(method)) {
            registerAddNestedCreator(method, "addConfigured",
                    AddNestedCreator.ADD_CONFIGURED, false);
        } else if (isAddMethod(method)) {
            registerAddNestedCreator(method, "add",
                    AddNestedCreator.ADD, true);
        }
    }

    addText = addTextMethod;
}

private boolean registerAddTypeMethod(Method method) {
    String name = method.getName();
    Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length == 1
            && Void.TYPE.equals(method.getReturnType())
            && ("add".equals(name) || "addConfigured".equals(name))) {
        insertAddTypeMethod(method);
        return true;
    }

    return false;
}

private boolean isHiddenMethod(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length != 1) {
        return false;
    }

    if (ProjectComponent.class.isAssignableFrom(bean)
            && isHiddenSetMethod(method.getName(), parameterTypes[0])) {
        return true;
    }

    return isContainer()
            && "addTask".equals(method.getName())
            && Task.class.equals(parameterTypes[0]);
}

private boolean isAddTextMethod(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    return "addText".equals(method.getName())
            && Void.TYPE.equals(method.getReturnType())
            && parameterTypes.length == 1
            && String.class.equals(parameterTypes[0]);
}

private boolean isAttributeSetter(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    return method.getName().startsWith("set")
            && Void.TYPE.equals(method.getReturnType())
            && parameterTypes.length == 1
            && !parameterTypes[0].isArray();
}

private void registerAttributeSetter(Method method) {
    Class attributeType = method.getParameterTypes()[0];
    String propertyName = getPropertyName(method.getName(), "set");
    AttributeSetter existing =
            (AttributeSetter) attributeSetters.get(propertyName);

    if (shouldKeepExistingSetter(existing, attributeType)) {
        return;
    }

    AttributeSetter setter =
            createAttributeSetter(method, attributeType, propertyName);
    if (setter != null) {
        attributeTypes.put(propertyName, attributeType);
        attributeSetters.put(propertyName, setter);
    }
}

private boolean shouldKeepExistingSetter(AttributeSetter existing,
                                         Class attributeType) {
    if (existing == null) {
        return false;
    }

    if (String.class.equals(attributeType)) {
        return true;
    }

    return java.io.File.class.equals(attributeType)
            && (Resource.class.equals(existing.type)
                || FileProvider.class.equals(existing.type));
}

private boolean isNestedCreator(Method method) {
    return method.getName().startsWith("create")
            && method.getParameterTypes().length == 0
            && !method.getReturnType().isArray()
            && !method.getReturnType().isPrimitive();
}

private void registerNestedCreator(Method method) {
    String propertyName = getPropertyName(method.getName(), "create");

    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, method.getReturnType());
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }
}

private boolean isAddConfiguredMethod(Method method) {
    return isNestedAddMethod(method, "addConfigured");
}

private boolean isAddMethod(Method method) {
    return isNestedAddMethod(method, "add");
}

private boolean isNestedAddMethod(Method method, String prefix) {
    Class[] parameterTypes = method.getParameterTypes();

    return method.getName().startsWith(prefix)
            && Void.TYPE.equals(method.getReturnType())
            && parameterTypes.length == 1
            && !String.class.equals(parameterTypes[0])
            && !parameterTypes[0].isArray()
            && !parameterTypes[0].isPrimitive();
}

private void registerAddNestedCreator(Method method, String prefix,
                                      int creatorType,
                                      boolean preserveConfiguredCreator) {
    Class nestedType = method.getParameterTypes()[0];

    try {
        Constructor constructor = getNestedConstructor(nestedType);
        String propertyName = getPropertyName(method.getName(), prefix);

        if (preserveConfiguredCreator
                && nestedTypes.get(propertyName) != null) {
            return;
        }

        nestedTypes.put(propertyName, nestedType);
        nestedCreators.put(propertyName,
                new AddNestedCreator(method, constructor, creatorType));
    } catch (NoSuchMethodException ex) {
        // The nested type cannot be instantiated by Ant.
    }
}

private Constructor getNestedConstructor(Class nestedType)
        throws NoSuchMethodException {
    try {
        return nestedType.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        return nestedType.getConstructor(new Class[] {Project.class});
    }
}
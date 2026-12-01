private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method addTextMethod = null;
    for (Method method : bean.getMethods()) {
        if (isGenericAddMethod(method)) {
            insertAddTypeMethod(method);
        } else if (!isHiddenMethod(method)) {
            addTextMethod = inspectMethod(method, addTextMethod);
        }
    }

    addText = addTextMethod;
}

private Method inspectMethod(final Method method, final Method addTextMethod) {
    final String name = method.getName();
    final Class returnType = method.getReturnType();
    final Class[] parameterTypes = method.getParameterTypes();

    if (isAddTextMethod(name, returnType, parameterTypes)) {
        return method;
    }
    if (isSetterMethod(name, returnType, parameterTypes)) {
        registerAttributeSetter(method, parameterTypes[0]);
    } else if (isCreatorMethod(name, returnType, parameterTypes)) {
        registerNestedCreator(method, returnType);
    } else if (isNestedAddMethod(name, returnType, parameterTypes)) {
        registerNestedAddMethod(method, parameterTypes[0],
                name.startsWith("addConfigured"));
    }

    return addTextMethod;
}

private boolean isGenericAddMethod(final Method method) {
    final String name = method.getName();
    return method.getParameterTypes().length == 1
            && Void.TYPE.equals(method.getReturnType())
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenMethod(final Method method) {
    final String name = method.getName();
    final Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length != 1) {
        return false;
    }

    if (ProjectComponent.class.isAssignableFrom(bean)
            && isHiddenSetMethod(name, parameterTypes[0])) {
        return true;
    }

    return isContainer()
            && "addTask".equals(name)
            && Task.class.equals(parameterTypes[0]);
}

private boolean isAddTextMethod(final String name,
                                final Class returnType,
                                final Class[] parameterTypes) {
    return "addText".equals(name)
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && String.class.equals(parameterTypes[0]);
}

private boolean isSetterMethod(final String name,
                               final Class returnType,
                               final Class[] parameterTypes) {
    return name.startsWith("set")
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && !parameterTypes[0].isArray();
}

private void registerAttributeSetter(final Method method,
                                     final Class parameterType) {
    final String propertyName = getPropertyName(method.getName(), "set");
    final AttributeSetter existing =
            (AttributeSetter) attributeSetters.get(propertyName);

    if (shouldKeepExistingSetter(existing, parameterType)) {
        return;
    }

    final AttributeSetter setter =
            createAttributeSetter(method, parameterType, propertyName);
    if (setter != null) {
        attributeTypes.put(propertyName, parameterType);
        attributeSetters.put(propertyName, setter);
    }
}

private boolean shouldKeepExistingSetter(final AttributeSetter existing,
                                         final Class parameterType) {
    if (existing == null) {
        return false;
    }
    if (String.class.equals(parameterType)) {
        return true;
    }
    return File.class.equals(parameterType)
            && (Resource.class.equals(existing.type)
                    || FileProvider.class.equals(existing.type));
}

private boolean isCreatorMethod(final String name,
                                final Class returnType,
                                final Class[] parameterTypes) {
    return name.startsWith("create")
            && parameterTypes.length == 0
            && !returnType.isArray()
            && !returnType.isPrimitive();
}

private void registerNestedCreator(final Method method,
                                   final Class returnType) {
    final String propertyName =
            getPropertyName(method.getName(), "create");

    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, returnType);
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }
}

private boolean isNestedAddMethod(final String name,
                                  final Class returnType,
                                  final Class[] parameterTypes) {
    return (name.startsWith("addConfigured") || name.startsWith("add"))
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && isNestedElementType(parameterTypes[0]);
}

private boolean isNestedElementType(final Class type) {
    return !String.class.equals(type)
            && !type.isArray()
            && !type.isPrimitive();
}

private void registerNestedAddMethod(final Method method,
                                     final Class nestedType,
                                     final boolean configured) {
    final Constructor constructor = findNestedConstructor(nestedType);
    if (constructor == null) {
        return;
    }

    final String prefix = configured ? "addConfigured" : "add";
    final String propertyName = getPropertyName(method.getName(), prefix);

    if (!configured && nestedTypes.get(propertyName) != null) {
        return;
    }

    final int creatorType = configured
            ? AddNestedCreator.ADD_CONFIGURED
            : AddNestedCreator.ADD;

    nestedTypes.put(propertyName, nestedType);
    nestedCreators.put(propertyName,
            new AddNestedCreator(method, constructor, creatorType));
}

private Constructor findNestedConstructor(final Class nestedType) {
    try {
        return nestedType.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ignored) {
        try {
            return nestedType.getConstructor(new Class[] {Project.class});
        } catch (NoSuchMethodException unavailable) {
            return null;
        }
    }
}
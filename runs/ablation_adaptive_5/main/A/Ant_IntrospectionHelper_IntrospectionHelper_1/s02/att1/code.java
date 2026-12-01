private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method textMethod = null;
    final Method[] methods = bean.getMethods();
    for (int i = 0; i < methods.length; i++) {
        textMethod = inspectMethod(methods[i], textMethod);
    }
    addText = textMethod;
}

private Method inspectMethod(final Method method, final Method currentTextMethod) {
    final String name = method.getName();
    final Class returnType = method.getReturnType();
    final Class[] parameterTypes = method.getParameterTypes();

    if (isAddTypeMethod(name, returnType, parameterTypes)) {
        insertAddTypeMethod(method);
        return currentTextMethod;
    }

    if (isHiddenMethod(name, parameterTypes)
            || isHiddenTaskContainerMethod(name, parameterTypes)) {
        return currentTextMethod;
    }

    if (isAddTextMethod(name, returnType, parameterTypes)) {
        return method;
    }

    if (isSetterMethod(name, returnType, parameterTypes)) {
        inspectSetter(method, name, parameterTypes[0]);
    } else if (isCreatorMethod(name, returnType, parameterTypes)) {
        inspectCreator(method, name, returnType);
    } else if (isNestedAddMethod(name, returnType, parameterTypes)) {
        inspectNestedAddMethod(method, name, parameterTypes[0]);
    }

    return currentTextMethod;
}

private boolean isAddTypeMethod(final String name, final Class returnType,
                                final Class[] parameterTypes) {
    return parameterTypes.length == 1
            && Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenMethod(final String name, final Class[] parameterTypes) {
    return ProjectComponent.class.isAssignableFrom(bean)
            && parameterTypes.length == 1
            && isHiddenSetMethod(name, parameterTypes[0]);
}

private boolean isHiddenTaskContainerMethod(final String name,
                                            final Class[] parameterTypes) {
    return isContainer()
            && parameterTypes.length == 1
            && "addTask".equals(name)
            && Task.class.equals(parameterTypes[0]);
}

private boolean isAddTextMethod(final String name, final Class returnType,
                                final Class[] parameterTypes) {
    return "addText".equals(name)
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && String.class.equals(parameterTypes[0]);
}

private boolean isSetterMethod(final String name, final Class returnType,
                               final Class[] parameterTypes) {
    return name.startsWith("set")
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && !parameterTypes[0].isArray();
}

private void inspectSetter(final Method method, final String methodName,
                           final Class parameterType) {
    final String propertyName = getPropertyName(methodName, "set");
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

private boolean isCreatorMethod(final String name, final Class returnType,
                                final Class[] parameterTypes) {
    return name.startsWith("create")
            && parameterTypes.length == 0
            && !returnType.isArray()
            && !returnType.isPrimitive();
}

private void inspectCreator(final Method method, final String methodName,
                            final Class returnType) {
    final String propertyName = getPropertyName(methodName, "create");

    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, returnType);
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }
}

private boolean isNestedAddMethod(final String name, final Class returnType,
                                  final Class[] parameterTypes) {
    return (name.startsWith("addConfigured") || name.startsWith("add"))
            && Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && !String.class.equals(parameterTypes[0])
            && !parameterTypes[0].isArray()
            && !parameterTypes[0].isPrimitive();
}

private void inspectNestedAddMethod(final Method method,
                                    final String methodName,
                                    final Class parameterType) {
    final boolean configured = methodName.startsWith("addConfigured");
    final String prefix = configured ? "addConfigured" : "add";
    final String propertyName = getPropertyName(methodName, prefix);

    if (!configured && nestedTypes.get(propertyName) != null) {
        return;
    }

    final Constructor constructor = findNestedConstructor(parameterType);
    if (constructor == null) {
        return;
    }

    final int addType = configured
            ? AddNestedCreator.ADD_CONFIGURED
            : AddNestedCreator.ADD;

    nestedTypes.put(propertyName, parameterType);
    nestedCreators.put(propertyName,
            new AddNestedCreator(method, constructor, addType));
}

private Constructor findNestedConstructor(final Class nestedType) {
    try {
        return nestedType.getConstructor(new Class[] {});
    } catch (NoSuchMethodException noDefaultConstructor) {
        try {
            return nestedType.getConstructor(new Class[] {Project.class});
        } catch (NoSuchMethodException noProjectConstructor) {
            return null;
        }
    }
}
private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method addTextMethod = null;
    Method[] methods = bean.getMethods();
    for (int i = 0; i < methods.length; i++) {
        Method textMethod = inspectMethod(methods[i]);
        if (textMethod != null) {
            addTextMethod = textMethod;
        }
    }
    addText = addTextMethod;
}

private Method inspectMethod(Method method) {
    String name = method.getName();
    Class returnType = method.getReturnType();
    Class[] parameterTypes = method.getParameterTypes();

    if (isAddTypeMethod(name, returnType, parameterTypes)) {
        insertAddTypeMethod(method);
        return null;
    }
    if (isHiddenMethod(name, parameterTypes)
            || isHiddenTaskContainerMethod(name, parameterTypes)) {
        return null;
    }
    if (isAddTextMethod(name, returnType, parameterTypes)) {
        return method;
    }
    if (isAttributeSetter(name, returnType, parameterTypes)) {
        registerAttributeSetter(method, name, parameterTypes[0]);
    } else if (isNestedCreator(name, returnType, parameterTypes)) {
        registerNestedCreator(method, name, returnType);
    } else if (isNestedAdder(name, "addConfigured", returnType,
                             parameterTypes)) {
        registerNestedAdder(method, name, "addConfigured",
                            parameterTypes[0],
                            AddNestedCreator.ADD_CONFIGURED, false);
    } else if (isNestedAdder(name, "add", returnType, parameterTypes)) {
        registerNestedAdder(method, name, "add", parameterTypes[0],
                            AddNestedCreator.ADD, true);
    }
    return null;
}

private boolean isAddTypeMethod(String name, Class returnType,
                                Class[] parameterTypes) {
    return parameterTypes.length == 1
        && java.lang.Void.TYPE.equals(returnType)
        && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenMethod(String name, Class[] parameterTypes) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
        && parameterTypes.length == 1
        && isHiddenSetMethod(name, parameterTypes[0]);
}

private boolean isHiddenTaskContainerMethod(String name,
                                            Class[] parameterTypes) {
    return isContainer()
        && parameterTypes.length == 1
        && "addTask".equals(name)
        && org.apache.tools.ant.Task.class.equals(parameterTypes[0]);
}

private boolean isAddTextMethod(String name, Class returnType,
                                Class[] parameterTypes) {
    return "addText".equals(name)
        && java.lang.Void.TYPE.equals(returnType)
        && parameterTypes.length == 1
        && java.lang.String.class.equals(parameterTypes[0]);
}

private boolean isAttributeSetter(String name, Class returnType,
                                  Class[] parameterTypes) {
    return name.startsWith("set")
        && java.lang.Void.TYPE.equals(returnType)
        && parameterTypes.length == 1
        && !parameterTypes[0].isArray();
}

private void registerAttributeSetter(Method method, String methodName,
                                     Class parameterType) {
    String propertyName = getPropertyName(methodName, "set");
    AttributeSetter current =
        (AttributeSetter) attributeSetters.get(propertyName);

    if (shouldKeepAttributeSetter(current, parameterType)) {
        return;
    }

    AttributeSetter setter =
        createAttributeSetter(method, parameterType, propertyName);
    if (setter != null) {
        attributeTypes.put(propertyName, parameterType);
        attributeSetters.put(propertyName, setter);
    }
}

private boolean shouldKeepAttributeSetter(AttributeSetter current,
                                          Class parameterType) {
    if (current == null) {
        return false;
    }
    if (java.lang.String.class.equals(parameterType)) {
        return true;
    }
    return java.io.File.class.equals(parameterType)
        && (Resource.class.equals(current.type)
            || FileProvider.class.equals(current.type));
}

private boolean isNestedCreator(String name, Class returnType,
                                Class[] parameterTypes) {
    return name.startsWith("create")
        && !returnType.isArray()
        && !returnType.isPrimitive()
        && parameterTypes.length == 0;
}

private void registerNestedCreator(Method method, String methodName,
                                   Class returnType) {
    String propertyName = getPropertyName(methodName, "create");
    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, returnType);
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }
}

private boolean isNestedAdder(String name, String prefix, Class returnType,
                              Class[] parameterTypes) {
    return name.startsWith(prefix)
        && java.lang.Void.TYPE.equals(returnType)
        && parameterTypes.length == 1
        && !java.lang.String.class.equals(parameterTypes[0])
        && !parameterTypes[0].isArray()
        && !parameterTypes[0].isPrimitive();
}

private void registerNestedAdder(Method method, String methodName,
                                 String prefix, Class parameterType,
                                 int addType, boolean lowerPriority) {
    try {
        Constructor constructor = getNestedConstructor(parameterType);
        String propertyName = getPropertyName(methodName, prefix);

        if (lowerPriority && nestedTypes.get(propertyName) != null) {
            return;
        }

        nestedTypes.put(propertyName, parameterType);
        nestedCreators.put(propertyName,
            new AddNestedCreator(method, constructor, addType));
    } catch (NoSuchMethodException ex) {
        // The nested type cannot be instantiated by IntrospectionHelper.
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
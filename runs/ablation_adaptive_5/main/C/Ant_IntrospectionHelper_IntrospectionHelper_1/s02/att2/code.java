private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (int i = 0; i < methods.length; i++) {
        Method method = methods[i];

        if (isAddTypeMethod(method)) {
            insertAddTypeMethod(method);
        } else if (!shouldIgnoreMethod(method)) {
            if (isAddTextMethod(method)) {
                addTextMethod = method;
            } else {
                inspectMethod(method);
            }
        }
    }

    addText = addTextMethod;
}

private boolean isAddTypeMethod(Method method) {
    String name = method.getName();
    Class[] parameterTypes = method.getParameterTypes();

    return parameterTypes.length == 1
            && java.lang.Void.TYPE.equals(method.getReturnType())
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean shouldIgnoreMethod(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length != 1) {
        return false;
    }

    String name = method.getName();
    Class parameterType = parameterTypes[0];

    if (org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && isHiddenSetMethod(name, parameterType)) {
        return true;
    }

    return isContainer()
            && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(parameterType);
}

private boolean isAddTextMethod(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    return "addText".equals(method.getName())
            && java.lang.Void.TYPE.equals(method.getReturnType())
            && parameterTypes.length == 1
            && java.lang.String.class.equals(parameterTypes[0]);
}

private void inspectMethod(Method method) {
    String name = method.getName();
    Class returnType = method.getReturnType();
    Class[] parameterTypes = method.getParameterTypes();

    if (isAttributeSetter(name, returnType, parameterTypes)) {
        registerAttributeSetter(method, parameterTypes[0]);
    } else if (isNestedCreator(name, returnType, parameterTypes)) {
        registerNestedCreator(method, returnType);
    } else if (isNestedAdder(name, returnType, parameterTypes,
            "addConfigured")) {
        registerNestedAdder(method, parameterTypes[0], "addConfigured",
                AddNestedCreator.ADD_CONFIGURED, false);
    } else if (isNestedAdder(name, returnType, parameterTypes, "add")) {
        registerNestedAdder(method, parameterTypes[0], "add",
                AddNestedCreator.ADD, true);
    }
}

private boolean isAttributeSetter(String name, Class returnType,
                                  Class[] parameterTypes) {
    return name.startsWith("set")
            && java.lang.Void.TYPE.equals(returnType)
            && parameterTypes.length == 1
            && !parameterTypes[0].isArray();
}

private void registerAttributeSetter(Method method, Class parameterType) {
    String propertyName = getPropertyName(method.getName(), "set");
    AttributeSetter current =
            (AttributeSetter) attributeSetters.get(propertyName);

    if (!shouldReplaceAttributeSetter(current, parameterType)) {
        return;
    }

    AttributeSetter setter =
            createAttributeSetter(method, parameterType, propertyName);

    if (setter != null) {
        attributeTypes.put(propertyName, parameterType);
        attributeSetters.put(propertyName, setter);
    }
}

private boolean shouldReplaceAttributeSetter(AttributeSetter current,
                                             Class parameterType) {
    if (current == null) {
        return true;
    }

    if (java.lang.String.class.equals(parameterType)) {
        return false;
    }

    return !java.io.File.class.equals(parameterType)
            || (!Resource.class.equals(current.type)
                && !FileProvider.class.equals(current.type));
}

private boolean isNestedCreator(String name, Class returnType,
                                Class[] parameterTypes) {
    return name.startsWith("create")
            && !returnType.isArray()
            && !returnType.isPrimitive()
            && parameterTypes.length == 0;
}

private void registerNestedCreator(Method method, Class returnType) {
    String propertyName = getPropertyName(method.getName(), "create");

    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, returnType);
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }
}

private boolean isNestedAdder(String name, Class returnType,
                              Class[] parameterTypes, String prefix) {
    if (!name.startsWith(prefix)
            || !java.lang.Void.TYPE.equals(returnType)
            || parameterTypes.length != 1) {
        return false;
    }

    Class parameterType = parameterTypes[0];

    return !java.lang.String.class.equals(parameterType)
            && !parameterType.isArray()
            && !parameterType.isPrimitive();
}

private void registerNestedAdder(Method method, Class parameterType,
                                 String prefix, int addType,
                                 boolean preserveExisting) {
    try {
        Constructor constructor = getNestedConstructor(parameterType);
        String propertyName = getPropertyName(method.getName(), prefix);

        if (preserveExisting && nestedTypes.get(propertyName) != null) {
            return;
        }

        nestedTypes.put(propertyName, parameterType);
        nestedCreators.put(propertyName,
                new AddNestedCreator(method, constructor, addType));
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
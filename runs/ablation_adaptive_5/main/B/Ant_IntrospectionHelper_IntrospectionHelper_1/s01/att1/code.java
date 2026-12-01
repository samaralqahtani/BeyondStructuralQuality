private IntrospectionHelper(final Class bean) {
    this.bean = bean;

    Method[] methods = bean.getMethods();
    Method addTextMethod = null;

    for (int i = 0; i < methods.length; i++) {
        Method method = methods[i];

        if (registerAddTypeMethod(method) || isIgnoredMethod(method)) {
            continue;
        }
        if (isAddTextMethod(method)) {
            addTextMethod = method;
        } else if (registerAttributeSetter(method)) {
            continue;
        } else if (registerCreator(method)) {
            continue;
        } else if (registerNestedAdder(method, "addConfigured",
                AddNestedCreator.ADD_CONFIGURED)) {
            continue;
        } else {
            registerNestedAdder(method, "add", AddNestedCreator.ADD);
        }
    }

    addText = addTextMethod;
}

private boolean registerAddTypeMethod(Method method) {
    String name = method.getName();
    Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length == 1
            && java.lang.Void.TYPE.equals(method.getReturnType())
            && ("add".equals(name) || "addConfigured".equals(name))) {
        insertAddTypeMethod(method);
        return true;
    }
    return false;
}

private boolean isIgnoredMethod(Method method) {
    String name = method.getName();
    Class[] parameterTypes = method.getParameterTypes();

    if (parameterTypes.length != 1) {
        return false;
    }

    if (org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && isHiddenSetMethod(name, parameterTypes[0])) {
        return true;
    }

    return isContainer()
            && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(parameterTypes[0]);
}

private boolean isAddTextMethod(Method method) {
    Class[] parameterTypes = method.getParameterTypes();

    return "addText".equals(method.getName())
            && java.lang.Void.TYPE.equals(method.getReturnType())
            && parameterTypes.length == 1
            && java.lang.String.class.equals(parameterTypes[0]);
}

private boolean registerAttributeSetter(Method method) {
    String name = method.getName();
    Class[] parameterTypes = method.getParameterTypes();

    if (!name.startsWith("set")
            || !java.lang.Void.TYPE.equals(method.getReturnType())
            || parameterTypes.length != 1
            || parameterTypes[0].isArray()) {
        return false;
    }

    String propertyName = getPropertyName(name, "set");
    Class parameterType = parameterTypes[0];
    AttributeSetter current =
            (AttributeSetter) attributeSetters.get(propertyName);

    if (shouldReplaceAttributeSetter(current, parameterType)) {
        AttributeSetter setter =
                createAttributeSetter(method, parameterType, propertyName);
        if (setter != null) {
            attributeTypes.put(propertyName, parameterType);
            attributeSetters.put(propertyName, setter);
        }
    }

    return true;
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

private boolean registerCreator(Method method) {
    String name = method.getName();
    Class returnType = method.getReturnType();

    if (!name.startsWith("create")
            || returnType.isArray()
            || returnType.isPrimitive()
            || method.getParameterTypes().length != 0) {
        return false;
    }

    String propertyName = getPropertyName(name, "create");
    if (nestedCreators.get(propertyName) == null) {
        nestedTypes.put(propertyName, returnType);
        nestedCreators.put(propertyName, new CreateNestedCreator(method));
    }

    return true;
}

private boolean registerNestedAdder(Method method, String prefix, int type) {
    Class[] parameterTypes = method.getParameterTypes();

    if (!method.getName().startsWith(prefix)
            || !java.lang.Void.TYPE.equals(method.getReturnType())
            || parameterTypes.length != 1
            || java.lang.String.class.equals(parameterTypes[0])
            || parameterTypes[0].isArray()
            || parameterTypes[0].isPrimitive()) {
        return false;
    }

    Class nestedType = parameterTypes[0];
    String propertyName = getPropertyName(method.getName(), prefix);

    if (type == AddNestedCreator.ADD
            && nestedTypes.get(propertyName) != null) {
        return true;
    }

    Constructor constructor = getNestedConstructor(nestedType);
    if (constructor != null) {
        nestedTypes.put(propertyName, nestedType);
        nestedCreators.put(propertyName,
                new AddNestedCreator(method, constructor, type));
    }

    return true;
}

private Constructor getNestedConstructor(Class nestedType) {
    try {
        return nestedType.getConstructor(new Class[] {});
    } catch (NoSuchMethodException ex) {
        try {
            return nestedType.getConstructor(new Class[] {Project.class});
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }
}
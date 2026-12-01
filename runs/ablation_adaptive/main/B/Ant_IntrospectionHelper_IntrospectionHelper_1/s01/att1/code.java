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
            continue;
        }

        if (isHiddenSetMethod(name, args)) {
            continue;
        }

        if (isAddTaskMethod(name, args)) {
            continue;
        }

        if (isAddTextMethod(name, returnType, args)) {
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
    // implementation of handling set method
}

private void handleCreateMethod(Method m, Class returnType) {
    // implementation of handling create method
}

private void handleAddConfiguredMethod(Method m, Class[] args) {
    // implementation of handling addConfigured method
}

private void handleAddMethod(Method m, Class[] args) {
    // implementation of handling add method
}
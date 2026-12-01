private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (Method m : methods) {
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();
        if (isAddConfiguredPattern(name, returnType, args)) {
            insertAddTypeMethod(m);
            continue;
        }
        if (isHiddenSetMethod(name, args)) {
            continue;
        }
        if (isAddTaskPattern(name, args)) {
            continue;
        }
        if (isAddTextPattern(name, returnType, args)) {
            addTextMethod = m;
        } else if (isSetPattern(name, returnType, args)) {
            handleSetPattern(m, args);
        } else if (isCreatePattern(name, returnType, args)) {
            handleCreatePattern(m, returnType);
        } else if (isAddConfiguredPattern(name, returnType, args)) {
            handleAddConfiguredPattern(m, args);
        } else if (isAddPattern(name, returnType, args)) {
            handleAddPattern(m, args);
        }
    }
    addText = addTextMethod;
}

private boolean isAddConfiguredPattern(String name, Class returnType, Class[] args) {
    return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
            && ("add".equals(name) || "addConfigured".equals(name));
}

private boolean isHiddenSetMethod(String name, Class[] args) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
            && args.length == 1 && isHiddenSetMethod(name, args[0]);
}

private boolean isAddTaskPattern(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name)
            && org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isAddTextPattern(String name, Class returnType, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isSetPattern(String name, Class returnType, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray();
}

private boolean isCreatePattern(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0;
}

private boolean isAddConfiguredPattern(String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private boolean isAddPattern(String name, Class returnType, Class[] args) {
    return name.startsWith("add")
            && java.lang.Void.TYPE.equals(returnType) && args.length == 1
            && !java.lang.String.class.equals(args[0])
            && !args[0].isArray() && !args[0].isPrimitive();
}

private void handleSetPattern(Method m, Class[] args) {
    // implementation of handleSetPattern
}

private void handleCreatePattern(Method m, Class returnType) {
    // implementation of handleCreatePattern
}

private void handleAddConfiguredPattern(Method m, Class[] args) {
    // implementation of handleAddConfiguredPattern
}

private void handleAddPattern(Method m, Class[] args) {
    // implementation of handleAddPattern
}
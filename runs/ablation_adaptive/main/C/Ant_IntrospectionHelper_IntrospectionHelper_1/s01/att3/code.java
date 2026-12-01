private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (Method m : methods) {
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();
        if (args.length == 1 && java.lang.Void.TYPE.equals(returnType)) {
            handleAddConfiguredPattern(m, name, args);
            handleAddPattern(m, name, args);
            handleAddTextPattern(m, name, args);
        }
        handleSetPattern(m, name, returnType, args);
        handleCreatePattern(m, name, returnType, args);
    }
    addText = addTextMethod;
}

private void handleAddConfiguredPattern(Method m, String name, Class[] args) {
    if (("add".equals(name) || "addConfigured".equals(name))) {
        insertAddTypeMethod(m);
    }
}

private void handleAddPattern(Method m, String name, Class[] args) {
    if (isContainer() && "addTask".equals(name) && org.apache.tools.ant.Task.class.equals(args[0])) {
        return;
    }
}

private void handleAddTextPattern(Method m, String name, Class[] args) {
    if ("addText".equals(name) && java.lang.String.class.equals(args[0])) {
        addTextMethod = m;
    }
}

private void handleSetPattern(Method m, String name, Class returnType, Class[] args) {
    if (name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
            && args.length == 1 && !args[0].isArray()) {
        processSetPattern(m, args);
    }
}

private void handleCreatePattern(Method m, String name, Class returnType, Class[] args) {
    if (name.startsWith("create") && !returnType.isArray()
            && !returnType.isPrimitive() && args.length == 0) {
        processCreatePattern(m, returnType);
    }
}

private void processSetPattern(Method m, Class[] args) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    if (as != null) {
        if (java.lang.String.class.equals(args[0])) {
            return;
        }
        if (java.io.File.class.equals(args[0])) {
            if (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)) {
                return;
            }
        }
    }
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private void processCreatePattern(Method m, Class returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}
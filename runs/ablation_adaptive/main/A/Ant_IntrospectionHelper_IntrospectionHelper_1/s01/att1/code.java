private void processAddConfiguredMethod(Method m, Class[] args, String name) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m, constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private void processAddMethod(Method m, Class[] args, String name) {
    try {
        Constructor constructor = getConstructor(args[0]);
        String propName = getPropertyName(name, "add");
        if (nestedTypes.get(propName) != null) {
            return;
        }
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m, constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private Constructor getConstructor(Class arg) throws NoSuchMethodException {
    try {
        return arg.getConstructor(new Class[]{});
    } catch (NoSuchMethodException ex) {
        return arg.getConstructor(new Class[]{Project.class});
    }
}

private void processCreateMethod(Method m, String name, Class returnType) {
    String propName = getPropertyName(name, "create");
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, returnType);
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private void processSetMethod(Method m, Class[] args, String name) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    if (as != null && isIgnorableSetMethod(args, as)) {
        return;
    }
    as = createAttributeSetter(m, args[0], propName);
    if (as != null) {
        attributeTypes.put(propName, args[0]);
        attributeSetters.put(propName, as);
    }
}

private boolean isIgnorableSetMethod(Class[] args, AttributeSetter as) {
    return java.lang.String.class.equals(args[0]) || (java.io.File.class.equals(args[0]) && (Resource.class.equals(as.type) || FileProvider.class.equals(as.type)));
}

private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (Method m : methods) {
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();

        if (args.length == 1 && java.lang.Void.TYPE.equals(returnType)) {
            if ("add".equals(name) || "addConfigured".equals(name)) {
                insertAddTypeMethod(m);
                continue;
            }
            if (isProjectComponent(bean, name, args) || isContainerTask(name, args)) {
                continue;
            }
            if (isAddTextMethod(name, args)) {
                addTextMethod = m;
            } else if (isSetMethod(name, args)) {
                processSetMethod(m, args, name);
            }
        } else if (isCreateMethod(name, returnType, args)) {
            processCreateMethod(m, name, returnType);
        } else if (isAddConfiguredMethod(name, returnType, args)) {
            processAddConfiguredMethod(m, args, name);
        } else if (isAddMethod(name, returnType, args)) {
            processAddMethod(m, args, name);
        }
    }
    addText = addTextMethod;
}

private boolean isAddMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("add") && java.lang.Void.TYPE.equals(returnType) && args.length == 1 && !java.lang.String.class.equals(args[0]) && !args[0].isArray() && !args[0].isPrimitive();
}

private boolean isAddConfiguredMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("addConfigured") && java.lang.Void.TYPE.equals(returnType) && args.length == 1 && !java.lang.String.class.equals(args[0]) && !args[0].isArray() && !args[0].isPrimitive();
}

private boolean isCreateMethod(String name, Class returnType, Class[] args) {
    return name.startsWith("create") && !returnType.isArray() && !returnType.isPrimitive() && args.length == 0;
}

private boolean isSetMethod(String name, Class[] args) {
    return name.startsWith("set") && java.lang.Void.TYPE.equals(returnType) && args.length == 1 && !args[0].isArray();
}

private boolean isAddTextMethod(String name, Class[] args) {
    return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType) && args.length == 1 && java.lang.String.class.equals(args[0]);
}

private boolean isContainerTask(String name, Class[] args) {
    return isContainer() && args.length == 1 && "addTask".equals(name) && org.apache.tools.ant.Task.class.equals(args[0]);
}

private boolean isProjectComponent(Class bean, String name, Class[] args) {
    return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean) && args.length == 1 && isHiddenSetMethod(name, args[0]);
}
private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    attributeTypes = new Hashtable();
    attributeSetters = new Hashtable();
    nestedTypes = new Hashtable();
    nestedCreators = new Hashtable();
    addTypeMethods = new ArrayList();
    
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    
    for (int i = 0; i < methods.length; i++) {
        final Method m = methods[i];
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();

        // check of add[Configured](Class) pattern
        if (args.length == 1 && java.lang.Void.TYPE.equals(returnType)
                && ("add".equals(name) || "addConfigured".equals(name))) {
            insertAddTypeMethod(m);
            continue;
        }
        
        // not really user settable properties on tasks/project components
        if (org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
                && args.length == 1 && isHiddenSetMethod(name, args[0])) {
            continue;
        }
        
        // hide addTask for TaskContainers
        if (isContainer() && args.length == 1 && "addTask".equals(name)
                && org.apache.tools.ant.Task.class.equals(args[0])) {
            continue;
        }
        
        if ("addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
                && args.length == 1 && java.lang.String.class.equals(args[0])) {
            addTextMethod = m;
        } else if (name.startsWith("set") && java.lang.Void.TYPE.equals(returnType)
                && args.length == 1 && !args[0].isArray()) {
            handleSetterMethod(m, name, args);
        } else if (name.startsWith("create") && !returnType.isArray()
                && !returnType.isPrimitive() && args.length == 0) {
            handleCreateMethod(m, name);
        } else if (name.startsWith("addConfigured")
                && java.lang.Void.TYPE.equals(returnType) && args.length == 1
                && !java.lang.String.class.equals(args[0])
                && !args[0].isArray() && !args[0].isPrimitive()) {
            handleAddConfiguredMethod(m, args);
        } else if (name.startsWith("add")
                && java.lang.Void.TYPE.equals(returnType) && args.length == 1
                && !java.lang.String.class.equals(args[0])
                && !args[0].isArray() && !args[0].isPrimitive()) {
            handleAddMethod(m, args);
        }
    }
    addText = addTextMethod;
}

private void handleSetterMethod(Method m, String name, Class[] args) {
    String propName = getPropertyName(name, "set");
    AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
    if (as != null) {
        if (java.lang.String.class.equals(args[0])) {
            return;
        }
        if (java.io.File.class.equals(args[0])) {
            // Ant Resources/FileProviders override java.io.File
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

private void handleCreateMethod(Method m, String name) {
    String propName = getPropertyName(name, "create");
    // Check if a create of this property is already present
    // add takes preference over create for CB purposes
    if (nestedCreators.get(propName) == null) {
        nestedTypes.put(propName, m.getReturnType());
        nestedCreators.put(propName, new CreateNestedCreator(m));
    }
}

private void handleAddConfiguredMethod(Method m, Class[] args) {
    try {
        Constructor constructor = null;
        try {
            constructor = args[0].getConstructor(new Class[] {});
        } catch (NoSuchMethodException ex) {
            constructor = args[0].getConstructor(new Class[] {Project.class});
        }
        String propName = getPropertyName(m.getName(), "addConfigured");
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
            constructor, AddNestedCreator.ADD_CONFIGURED));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}

private void handleAddMethod(Method m, Class[] args) {
    try {
        Constructor constructor = null;
        try {
            constructor = args[0].getConstructor(new Class[] {});
        } catch (NoSuchMethodException ex) {
            constructor = args[0].getConstructor(new Class[] {Project.class});
        }
        String propName = getPropertyName(m.getName(), "add");
        if (nestedTypes.get(propName) != null) {
            return;
        }
        nestedTypes.put(propName, args[0]);
        nestedCreators.put(propName, new AddNestedCreator(m,
                constructor, AddNestedCreator.ADD));
    } catch (NoSuchMethodException nse) {
        // ignore
    }
}
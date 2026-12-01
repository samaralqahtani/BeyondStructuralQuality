*
     * @see #getHelper(Class)
     */
    private IntrospectionHelper(final Class bean) {
        this.bean = bean;
        Method[] methods = bean.getMethods();
        Method addTextMethod = null;
        
        for (int i = 0; i < methods.length; i++) {
            final Method m = methods[i];
            final String name = m.getName();
            Class returnType = m.getReturnType();
            Class[] args = m.getParameterTypes();

            // Check for add[Configured](Class) pattern
            if (isAddTypeMethod(m, name, returnType, args)) {
                insertAddTypeMethod(m);
                continue;
            }
            
            // Skip hidden set methods
            if (shouldSkipHiddenSetMethod(args, name)) {
                continue;
            }
            
            // Skip hidden addTask for TaskContainers
            if (shouldSkipAddTask(name, args)) {
                continue;
            }
            
            // Handle addText method
            if (isAddTextMethod(name, returnType, args)) {
                addTextMethod = m;
            } else if (isSetterMethod(name, returnType, args)) {
                handleSetterMethod(m, name, args);
            } else if (isCreateMethod(name, returnType, args)) {
                handleCreateMethod(m, name);
            } else if (isAddConfiguredMethod(name, returnType, args)) {
                handleAddConfiguredMethod(m, args);
            } else if (isAddMethod(name, returnType, args)) {
                handleAddMethod(m, args);
            }
        }
        addText = addTextMethod;
    }

    private boolean isAddTypeMethod(Method m, String name, Class returnType, Class[] args) {
        return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
                && ("add".equals(name) || "addConfigured".equals(name));
    }

    private boolean shouldSkipHiddenSetMethod(Class[] args, String name) {
        return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
                && args.length == 1 && isHiddenSetMethod(name, args[0]);
    }

    private boolean shouldSkipAddTask(String name, Class[] args) {
        return isContainer() && args.length == 1 && "addTask".equals(name)
                && org.apache.tools.ant.Task.class.equals(args[0]);
    }

    private boolean isAddTextMethod(String name, Class returnType, Class[] args) {
        return "addText".equals(name) && java.lang.Void.TYPE.equals(returnType)
                && args.length == 1 && java.lang.String.class.equals(args[0]);
    }

    private boolean isSetterMethod(String name, Class returnType, Class[] args) {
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

    private void handleSetterMethod(Method m, String name, Class[] args) {
        String propName = getPropertyName(name, "set");
        AttributeSetter as = (AttributeSetter) attributeSetters.get(propName);
        
        if (as != null) {
            if (shouldSkipSetterOverride(as, args)) {
                return;
            }
        }
        
        AttributeSetter newAs = createAttributeSetter(m, args[0], propName);
        if (newAs != null) {
            attributeTypes.put(propName, args[0]);
            attributeSetters.put(propName, newAs);
        }
    }

    private boolean shouldSkipSetterOverride(AttributeSetter as, Class[] args) {
        if (java.lang.String.class.equals(args[0])) {
            return true;
        }
        if (java.io.File.class.equals(args[0])) {
            return Resource.class.equals(as.type) || FileProvider.class.equals(as.type);
        }
        return false;
    }

    private void handleCreateMethod(Method m, String name) {
        String propName = getPropertyName(name, "create");
        if (nestedCreators.get(propName) == null) {
            nestedTypes.put(propName, m.getReturnType());
            nestedCreators.put(propName, new CreateNestedCreator(m));
        }
    }

    private void handleAddConfiguredMethod(Method m, Class[] args) {
        try {
            Constructor constructor = getConstructor(args[0]);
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
            Constructor constructor = getConstructor(args[0]);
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

    private Constructor getConstructor(Class clazz) throws NoSuchMethodException {
        try {
            return clazz.getConstructor(new Class[] {});
        } catch (NoSuchMethodException ex) {
            return clazz.getConstructor(new Class[] {Project.class});
        }
    }
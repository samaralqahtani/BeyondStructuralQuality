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

            // Handle add[Configured](Class) pattern
            if (isAddTypeMethod(name, returnType, args)) {
                insertAddTypeMethod(m);
                continue;
            }
            
            // Skip hidden set methods
            if (shouldSkipHiddenSetMethod(args, returnType)) {
                continue;
            }
            
            // Skip hidden addTask for TaskContainers
            if (shouldSkipAddTask(name, args)) {
                continue;
            }
            
            // Handle addText method
            if (isAddTextMethod(name, returnType, args)) {
                addTextMethod = m;
            } 
            // Handle setter methods
            else if (isSetterMethod(name, returnType, args)) {
                handleSetterMethod(m, name, args);
            } 
            // Handle creator methods
            else if (isCreateMethod(name, returnType, args)) {
                handleCreateMethod(m, name);
            } 
            // Handle addConfigured methods
            else if (isAddConfiguredMethod(name, returnType, args)) {
                handleAddConfiguredMethod(m, args);
            } 
            // Handle add methods
            else if (isAddMethod(name, returnType, args)) {
                handleAddMethod(m, args);
            }
        }
        addText = addTextMethod;
    }

    private boolean isAddTypeMethod(String name, Class returnType, Class[] args) {
        return args.length == 1 && java.lang.Void.TYPE.equals(returnType)
                && ("add".equals(name) || "addConfigured".equals(name));
    }

    private boolean shouldSkipHiddenSetMethod(Class[] args, Class returnType) {
        return org.apache.tools.ant.ProjectComponent.class.isAssignableFrom(bean)
                && args.length == 1 && isHiddenSetMethod(getMethodNameFromStack(), args[0]);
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
        
        if (shouldSkipSetterMethod(as, args)) {
            return;
        }
        
        as = createAttributeSetter(m, args[0], propName);
        if (as != null) {
            attributeTypes.put(propName, args[0]);
            attributeSetters.put(propName, as);
        }
    }

    private boolean shouldSkipSetterMethod(AttributeSetter as, Class[] args) {
        if (as != null) {
            if (java.lang.String.class.equals(args[0])) {
                return true;
            }
            if (java.io.File.class.equals(args[0])) {
                return Resource.class.equals(as.type) || FileProvider.class.equals(as.type);
            }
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
                return; // addConfigured has higher priority
            }
            
            nestedTypes.put(propName, args[0]);
            nestedCreators.put(propName, new AddNestedCreator(m,
                    constructor, AddNestedCreator.ADD));
        } catch (NoSuchMethodException nse) {
            // ignore
        }
    }

    private Constructor getConstructor(Class argClass) throws NoSuchMethodException {
        try {
            return argClass.getConstructor(new Class[] {});
        } catch (NoSuchMethodException ex) {
            return argClass.getConstructor(new Class[] {Project.class});
        }
    }

    private String getMethodNameFromStack() {
        // This is a placeholder - in the original code this would need to be determined differently
        return "";
    }
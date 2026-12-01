private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (int i = 0; i < methods.length; i++) {
        Method m = methods[i];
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

// ... rest of the methods remain the same as in the previous attempt
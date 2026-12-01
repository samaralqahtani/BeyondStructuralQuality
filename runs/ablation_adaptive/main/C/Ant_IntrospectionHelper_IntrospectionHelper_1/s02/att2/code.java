private IntrospectionHelper(final Class bean) {
    this.bean = bean;
    Method[] methods = bean.getMethods();
    Method addTextMethod = null;
    for (int i = 0; i < methods.length; i++) {
        Method m = methods[i];
        final String name = m.getName();
        Class returnType = m.getReturnType();
        Class[] args = m.getParameterTypes();
        if (isAddConfiguredMethod(name, returnType, args)) {
            insertAddTypeMethod(m);
        } else if (isHiddenSetMethod(name, args)) {
            continue;
        } else if (isAddTaskMethod(name, args)) {
            continue;
        } else if (isAddTextMethod(name, returnType, args)) {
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

// The rest of the methods remain the same as in the previous attempt.
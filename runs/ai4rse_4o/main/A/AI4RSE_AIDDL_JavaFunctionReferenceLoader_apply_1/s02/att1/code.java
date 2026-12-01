public Term apply(Term args) {
    try {
        Class<?> serviceClass = getServiceClass(args);
        Function functionInstance = createFunctionInstance(serviceClass);
        configureFunction(functionInstance, args);
        initializeFunction(functionInstance, args);
        SymbolicTerm uri = buildUri(args);
        this.fReg.addFunction(uri, functionInstance);
        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
        return null; // Unreachable due to System.exit in handleException, but required for compilation
    }
}

private Class<?> getServiceClass(Term args) throws ClassNotFoundException {
    Term javaClass = args.get(JavaClass);
    String className = javaClass.toString();
    return Class.forName(className);
}

@SuppressWarnings("unchecked")
private Function createFunctionInstance(Class<?> serviceClass) throws NoSuchMethodException, InstantiationException, IllegalAccessException, InvocationTargetException {
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term args) {
    Term config = args.get(ConfigKey);
    if (config != null && function instanceof ConfigurableFunction) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
}

private void initializeFunction(Function function, Term args) {
    Term init = args.get(InitKey);
    if (init != null && function instanceof InitializableFunction) {
        ((InitializableFunction) function).initialize(init);
    }
}

private SymbolicTerm buildUri(Term args) {
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module) != null ? args.get(Module).asSym() : null;
    return module != null ? name.concat(module) : name;
}

private void handleException(Exception e) {
    e.printStackTrace();
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    System.exit(1);
}
public Term apply(Term args) {
    try {
        Term javaClass = args.get(JavaClass);
        Term init = args.get(InitKey);
        Term config = args.get(ConfigKey);

        SymbolicTerm name = args.get(Name).asSym();
        SymbolicTerm module = args.get(Module).asSym();

        String className = javaClass.toString();

        Function functionInstance = createFunctionInstance(className);
        configureFunction(functionInstance, config);
        initializeFunction(functionInstance, init);

        SymbolicTerm uri = buildUri(name, module);
        this.fReg.addFunction(uri, functionInstance);

        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
        return null; // This line ensures the method always returns a value
    }
}

private Function createFunctionInstance(String className) throws ClassNotFoundException, NoSuchMethodException, 
        IllegalAccessException, InvocationTargetException, InstantiationException {
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term config) {
    if (config != null && function instanceof ConfigurableFunction) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
}

private void initializeFunction(Function function, Term init) {
    if (init != null && function instanceof InitializableFunction) {
        ((InitializableFunction) function).initialize(init);
    }
}

private SymbolicTerm buildUri(SymbolicTerm name, SymbolicTerm module) {
    return (module != null) ? name.concat(module) : name;
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}
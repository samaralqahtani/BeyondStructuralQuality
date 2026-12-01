public Term apply(Term args) {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);

    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();

    String className = javaClass.toString();

    try {
        Function functionInstance = createFunctionInstance(className);
        configureFunction(functionInstance, config);
        initializeFunction(functionInstance, init);

        SymbolicTerm uri = buildUri(name, module);
        this.fReg.addFunction(uri, functionInstance);

        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
    }
    return null;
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
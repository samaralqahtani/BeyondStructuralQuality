public Term apply(Term args) {
    try {
        Function function = createFunctionInstance(args);
        configureFunction(function, args);
        SymbolicTerm uri = createFunctionUri(args);
        this.fReg.addFunction(uri, function);
        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
        return null; // Unreachable due to System.exit in handleException, but required for compilation
    }
}

private Function createFunctionInstance(Term args) throws ClassNotFoundException, NoSuchMethodException, 
        IllegalAccessException, InvocationTargetException, InstantiationException {
    String className = args.get(JavaClass).toString();
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term args) {
    Term config = args.get(ConfigKey);
    Term init = args.get(InitKey);

    if (config != null && function instanceof ConfigurableFunction) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    if (init != null && function instanceof InitializableFunction) {
        ((InitializableFunction) function).initialize(init);
    }
}

private SymbolicTerm createFunctionUri(Term args) {
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module) != null ? args.get(Module).asSym() : null;

    return (module != null) ? name.concat(module) : name;
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}
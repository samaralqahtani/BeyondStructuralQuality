public Term apply(Term args) {
    try {
        Function function = createFunctionInstance(args.get(JavaClass).toString());
        configureFunction(function, args.get(ConfigKey), args.get(InitKey));
        SymbolicTerm uri = createFunctionUri(args.get(Name), args.get(Module));
        this.fReg.addFunction(uri, function);
        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
        return null; // Unreachable due to System.exit, but required for compilation
    }
}

private Function createFunctionInstance(String className) throws ClassNotFoundException, NoSuchMethodException, 
        IllegalAccessException, InvocationTargetException, InstantiationException {
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term config, Term init) {
    if (config != null && function instanceof ConfigurableFunction) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    if (init != null && function instanceof InitializableFunction) {
        ((InitializableFunction) function).initialize(init);
    }
}

private SymbolicTerm createFunctionUri(Term nameTerm, Term moduleTerm) {
    SymbolicTerm name = nameTerm.asSym();
    SymbolicTerm module = moduleTerm != null ? moduleTerm.asSym() : null;
    return module != null ? name.concat(module) : name;
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}
public Term apply(Term args) {
    try {
        String className = args.get(JavaClass).toString();
        Function function = instantiateFunction(className);
        configureFunction(function, args.get(ConfigKey), args.get(InitKey));
        SymbolicTerm uri = buildFunctionUri(args.get(Name), args.get(Module));
        this.fReg.addFunction(uri, function);
        return Term.fref(uri, fReg);
    } catch (Exception e) {
        handleException(e);
        return null; // Unreachable due to System.exit, but required for compilation
    }
}

private Function instantiateFunction(String className) throws ClassNotFoundException, NoSuchMethodException, 
        IllegalAccessException, InvocationTargetException, InstantiationException {
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term config, Term init) {
    if (function instanceof ConfigurableFunction && config != null) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    if (function instanceof InitializableFunction && init != null) {
        ((InitializableFunction) function).initialize(init);
    }
}

private SymbolicTerm buildFunctionUri(Term nameTerm, Term moduleTerm) {
    SymbolicTerm name = nameTerm.asSym();
    if (moduleTerm != null) {
        SymbolicTerm module = moduleTerm.asSym();
        return name.concat(module);
    }
    return name;
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        ((InvocationTargetException) e).getTargetException().printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}
public Term apply(Term args) {
    try {
        return processFunctionRegistration(args);
    } catch (Exception e) {
        handleFunctionException(e);
        return null;
    }
}

private Term processFunctionRegistration(Term args) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    
    String className = args.get(JavaClass).toString();
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    Function function = createAndConfigureFunction(className, config, init);
    SymbolicTerm uri = buildUri(name, module);
    
    this.fReg.addFunction(uri, function);
    return Term.fref(uri, fReg);
}

private Function createAndConfigureFunction(String className, Term config, Term init) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    
    Function function = instantiateFunction(className);
    
    if (config != null && (function instanceof ConfigurableFunction)) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    
    if (init != null && (function instanceof InitializableFunction)) {
        ((InitializableFunction) function).initialize(init);
    }
    
    return function;
}

private Function instantiateFunction(String className) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private SymbolicTerm buildUri(SymbolicTerm name, SymbolicTerm module) {
    return (module != null) ? name.concat(module) : name;
}

private void handleFunctionException(Exception e) {
    if (e instanceof InvocationTargetException) {
        Throwable targetException = ((InvocationTargetException) e).getTargetException();
        if (targetException != null) {
            targetException.printStackTrace();
        }
    }
    e.printStackTrace();
    System.exit(1);
}
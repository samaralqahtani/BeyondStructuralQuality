public Term apply(Term args) {
    try {
        return createAndRegisterFunction(args);
    } catch (Exception e) {
        handleFunctionCreationError(e);
        return null;
    }
}

private Term createAndRegisterFunction(Term args) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    String className = javaClass.toString();
    
    Function function = instantiateFunction(className);
    configureFunction(function, config, init);
    
    SymbolicTerm uri = module != null ? name.concat(module) : name;
    this.fReg.addFunction(uri, function);
    
    return Term.fref(uri, fReg);
}

private Function instantiateFunction(String className) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term config, Term init) {
    if (config != null && (function instanceof ConfigurableFunction)) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    
    if (init != null && (function instanceof InitializableFunction)) {
        ((InitializableFunction) function).initialize(init);
    }
}

private void handleFunctionCreationError(Exception e) {
    if (e instanceof InvocationTargetException) {
        Throwable targetException = ((InvocationTargetException) e).getTargetException();
        if (targetException != null) {
            targetException.printStackTrace();
        }
    }
    e.printStackTrace();
    System.exit(1);
}
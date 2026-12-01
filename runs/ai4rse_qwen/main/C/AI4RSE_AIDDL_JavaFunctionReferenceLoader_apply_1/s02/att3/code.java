public Term apply(Term args) {
    try {
        Function function = createFunction(args);
        configureFunction(function, args);
        initializeFunction(function, args);
        registerFunction(function, args);
        
        return createFunctionReference(args, function);
    } catch (Exception e) {
        handleException(e);
        return null;
    }
}

private Function createFunction(Term args) throws ClassNotFoundException, 
        NoSuchMethodException, InstantiationException, IllegalAccessException, 
        InvocationTargetException {
    String className = args.get(JavaClass).toString();
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    return constructor.newInstance();
}

private void configureFunction(Function function, Term args) {
    Term config = args.get(ConfigKey);
    if (config != null && (function instanceof ConfigurableFunction)) {
        ((ConfigurableFunction) function).configure(
            config.asCollection().getMap(), this.fReg);
    }
}

private void initializeFunction(Function function, Term args) {
    Term init = args.get(InitKey);
    if (init != null && (function instanceof InitializableFunction)) {
        ((InitializableFunction) function).initialize(init);
    }
}

private void registerFunction(Function function, Term args) {
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    SymbolicTerm uri = module != null ? name.concat(module) : name;
    this.fReg.addFunction(uri, function);
}

private FunctionReferenceTerm createFunctionReference(Term args, Function function) {
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    SymbolicTerm uri = module != null ? name.concat(module) : name;
    return Term.fref(uri, fReg);
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        Throwable targetException = ((InvocationTargetException) e).getTargetException();
        if (targetException != null) {
            targetException.printStackTrace();
        }
    }
    e.printStackTrace();
    System.exit(1);
}
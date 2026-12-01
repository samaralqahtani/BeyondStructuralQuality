public Term apply(Term args) {
    Term javaClass = args.get(JavaClass);
    Term init = args.get(InitKey);
    Term config = args.get(ConfigKey);
    
    SymbolicTerm name = args.get(Name).asSym();
    SymbolicTerm module = args.get(Module).asSym();
    
    String className = javaClass.toString();
    
    try {
        Function function = createAndConfigureFunction(className, config, init);
        SymbolicTerm uri = buildFunctionUri(name, module);
        registerFunction(uri, function);
        
        FunctionReferenceTerm functionRef = Term.fref(uri, fReg);
        return functionRef;
    } catch (Exception e) {
        handleException(e);
        return null;
    }
}

private Function createAndConfigureFunction(String className, Term config, Term init) 
        throws ClassNotFoundException, NoSuchMethodException, InstantiationException, 
               IllegalAccessException, InvocationTargetException {
    Class<?> serviceClass = Class.forName(className);
    @SuppressWarnings("unchecked")
    Constructor<Function> constructor = (Constructor<Function>) serviceClass.getConstructor();
    Function function = constructor.newInstance();
    
    if (config != null && (function instanceof ConfigurableFunction)) {
        ((ConfigurableFunction) function).configure(config.asCollection().getMap(), this.fReg);
    }
    
    if (init != null && (function instanceof InitializableFunction)) {
        ((InitializableFunction) function).initialize(init);
    }
    
    return function;
}

private SymbolicTerm buildFunctionUri(SymbolicTerm name, SymbolicTerm module) {
    if (module != null) {
        return name.concat(module);
    }
    return name;
}

private void registerFunction(SymbolicTerm uri, Function function) {
    this.fReg.addFunction(uri, function);
}

private void handleException(Exception e) {
    if (e instanceof InvocationTargetException) {
        Throwable targetException = ((InvocationTargetException) e).getTargetException();
        targetException.printStackTrace();
    }
    e.printStackTrace();
    System.exit(1);
}